package com.dueping.service;

import com.dueping.dto.subscription.CheckoutRequest;
import com.dueping.dto.subscription.CheckoutResponse;
import com.dueping.dto.subscription.SubscriptionPlanResponse;
import com.dueping.dto.subscription.SubscriptionResponse;
import com.dueping.entity.Business;
import com.dueping.entity.Subscription;
import com.dueping.entity.SubscriptionPlan;
import com.dueping.entity.enums.BillingPeriod;
import com.dueping.entity.enums.PlanCode;
import com.dueping.entity.enums.SubscriptionStatus;
import com.dueping.exception.BadRequestException;
import com.dueping.exception.ForbiddenException;
import com.dueping.exception.ResourceNotFoundException;
import com.dueping.exception.SubscriptionLimitException;
import com.dueping.repository.BusinessRepository;
import com.dueping.repository.InvoiceRepository;
import com.dueping.repository.SubscriptionPlanRepository;
import com.dueping.repository.SubscriptionRepository;
import com.dueping.util.DateUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final BusinessRepository businessRepository;
    private final InvoiceRepository invoiceRepository;
    private final RazorpayGateway razorpayGateway;
    private final ObjectMapper objectMapper;

    @Transactional
    public Subscription assignFreePlan(Business business) {
        SubscriptionPlan freePlan = planRepository.findByCode(PlanCode.FREE)
                .orElseThrow(() -> new IllegalStateException("FREE subscription plan is not seeded"));
        Subscription subscription = Subscription.builder()
                .business(business)
                .plan(freePlan)
                .status(SubscriptionStatus.ACTIVE)
                .billingPeriod(BillingPeriod.MONTHLY)
                .startDate(DateUtils.today())
                .provider("NONE")
                .build();
        return subscriptionRepository.save(subscription);
    }

    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponse> listPlans() {
        return planRepository.findByActiveTrueOrderByMonthlyPriceAsc()
                .stream()
                .map(this::toPlanResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SubscriptionResponse getCurrentSubscription(Long businessId) {
        Subscription subscription = getOrCreateSubscription(businessId);
        long usedThisMonth = invoiceRepository.countCreatedInPeriod(
                businessId,
                DateUtils.startOfCurrentMonth(),
                DateUtils.startOfNextMonth()
        );
        return SubscriptionResponse.builder()
                .id(subscription.getId())
                .status(subscription.getStatus())
                .billingPeriod(subscription.getBillingPeriod())
                .startDate(subscription.getStartDate())
                .endDate(subscription.getEndDate())
                .provider(subscription.getProvider())
                .invoicesUsedThisMonth(usedThisMonth)
                .plan(toPlanResponse(subscription.getPlan()))
                .build();
    }

    @Transactional(readOnly = true)
    public void enforceInvoiceCreationLimit(Long businessId) {
        Subscription subscription = getOrCreateSubscription(businessId);
        SubscriptionPlan plan = subscription.getPlan();
        if (plan.getMaxInvoicesPerMonth() == null) {
            return;
        }
        long usedThisMonth = invoiceRepository.countCreatedInPeriod(
                businessId,
                DateUtils.startOfCurrentMonth(),
                DateUtils.startOfNextMonth()
        );
        if (usedThisMonth >= plan.getMaxInvoicesPerMonth()) {
            throw new SubscriptionLimitException(
                    "Monthly invoice limit reached for your " + plan.getName() + " plan ("
                            + plan.getMaxInvoicesPerMonth() + " invoices/month). "
                            + "Upgrade to Starter or Business for unlimited invoices."
            );
        }
    }

    @Transactional(readOnly = true)
    public void enforceCsvExportAllowed(Long businessId) {
        Subscription subscription = getOrCreateSubscription(businessId);
        if (!Boolean.TRUE.equals(subscription.getPlan().getCsvExportEnabled())) {
            throw new SubscriptionLimitException(
                    "CSV exports are available on the Business plan (₹499/month). "
                            + "Upgrade your plan in Settings → Subscription."
            );
        }
    }

    @Transactional
    public CheckoutResponse initiateCheckout(Long businessId, CheckoutRequest request) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
        SubscriptionPlan plan = planRepository.findByCode(request.getPlanCode())
                .orElseThrow(() -> new ResourceNotFoundException("Subscription plan not found"));

        if (plan.getCode() == PlanCode.FREE) {
            throw new BadRequestException("You do not need checkout for the Free plan");
        }
        return razorpayGateway.createCheckoutOrder(
                business,
                plan,
                request.getBillingPeriod() != null ? request.getBillingPeriod() : BillingPeriod.MONTHLY
        );
    }

    @Transactional
    public void handleWebhook(String payload, String signature) {
        if (!razorpayGateway.verifyWebhookSignature(payload, signature)) {
            throw new ForbiddenException("Invalid webhook signature");
        }
        try {
            JsonNode root = objectMapper.readTree(payload);
            String event = root.path("event").asText("");
            log.info("Verified Razorpay webhook received: event={}", event);

            if ("subscription.activated".equals(event) || "subscription.charged".equals(event)) {
                String providerSubId = root.path("payload").path("subscription").path("entity").path("id").asText("");
                if (!providerSubId.isBlank()) {
                    subscriptionRepository.findByProviderSubscriptionId(providerSubId).ifPresent(sub -> {
                        sub.setStatus(SubscriptionStatus.ACTIVE);
                        sub.setEndDate(LocalDate.now(DateUtils.INDIA_ZONE).plusMonths(1));
                        subscriptionRepository.save(sub);
                    });
                }
            } else if ("subscription.cancelled".equals(event)) {
                String providerSubId = root.path("payload").path("subscription").path("entity").path("id").asText("");
                if (!providerSubId.isBlank()) {
                    subscriptionRepository.findByProviderSubscriptionId(providerSubId).ifPresent(sub -> {
                        sub.setStatus(SubscriptionStatus.CANCELLED);
                        subscriptionRepository.save(sub);
                    });
                }
            }
        } catch (Exception ex) {
            log.warn("Failed to process verified webhook payload: {}", ex.getMessage());
            throw new BadRequestException("Invalid webhook payload");
        }
    }

    @Transactional(readOnly = true)
    public Subscription getOrCreateSubscription(Long businessId) {
        return subscriptionRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    SubscriptionPlan freePlan = planRepository.findByCode(PlanCode.FREE)
                            .orElseThrow(() -> new IllegalStateException("FREE plan not seeded"));
                    Business business = businessRepository.findById(businessId)
                            .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
                    return Subscription.builder()
                            .business(business)
                            .plan(freePlan)
                            .status(SubscriptionStatus.ACTIVE)
                            .billingPeriod(BillingPeriod.MONTHLY)
                            .startDate(DateUtils.today())
                            .provider("NONE")
                            .build();
                });
    }

    public SubscriptionPlanResponse toPlanResponse(SubscriptionPlan plan) {
        return SubscriptionPlanResponse.builder()
                .id(plan.getId())
                .code(plan.getCode())
                .name(plan.getName())
                .description(plan.getDescription())
                .monthlyPrice(plan.getMonthlyPrice())
                .currency(plan.getCurrency())
                .maxInvoicesPerMonth(plan.getMaxInvoicesPerMonth())
                .maxCustomers(plan.getMaxCustomers())
                .pdfEnabled(Boolean.TRUE.equals(plan.getPdfEnabled()))
                .whatsappEnabled(Boolean.TRUE.equals(plan.getWhatsappEnabled()))
                .reportsEnabled(Boolean.TRUE.equals(plan.getReportsEnabled()))
                .csvExportEnabled(Boolean.TRUE.equals(plan.getCsvExportEnabled()))
                .customBrandingEnabled(Boolean.TRUE.equals(plan.getCustomBrandingEnabled()))
                .build();
    }
}
