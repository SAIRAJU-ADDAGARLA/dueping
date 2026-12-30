package com.dueping.config;

import com.dueping.entity.SubscriptionPlan;
import com.dueping.entity.enums.PlanCode;
import com.dueping.repository.SubscriptionPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final SubscriptionPlanRepository planRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensurePlan(
                PlanCode.FREE,
                "Free",
                "Perfect for getting started with simple invoicing and pending payment tracking.",
                BigDecimal.ZERO,
                10,
                null,
                true, true, true, false, false
        );
        ensurePlan(
                PlanCode.STARTER,
                "Starter",
                "Unlimited customers, unlimited invoices, PDF invoices, payment tracking, and WhatsApp reminders.",
                new BigDecimal("299.00"),
                null,
                null,
                true, true, true, false, false
        );
        ensurePlan(
                PlanCode.BUSINESS,
                "Business",
                "Everything in Starter plus advanced reports, CSV exports, and custom business branding.",
                new BigDecimal("499.00"),
                null,
                null,
                true, true, true, true, true
        );
    }

    private void ensurePlan(
            PlanCode code,
            String name,
            String description,
            BigDecimal monthlyPrice,
            Integer maxInvoicesPerMonth,
            Integer maxCustomers,
            boolean pdfEnabled,
            boolean whatsappEnabled,
            boolean reportsEnabled,
            boolean csvExportEnabled,
            boolean customBrandingEnabled
    ) {
        if (planRepository.findByCode(code).isPresent()) {
            return;
        }
        SubscriptionPlan plan = SubscriptionPlan.builder()
                .code(code)
                .name(name)
                .description(description)
                .monthlyPrice(monthlyPrice)
                .currency("INR")
                .maxInvoicesPerMonth(maxInvoicesPerMonth)
                .maxCustomers(maxCustomers)
                .pdfEnabled(pdfEnabled)
                .whatsappEnabled(whatsappEnabled)
                .reportsEnabled(reportsEnabled)
                .csvExportEnabled(csvExportEnabled)
                .customBrandingEnabled(customBrandingEnabled)
                .active(true)
                .build();
        planRepository.save(plan);
    }
}
