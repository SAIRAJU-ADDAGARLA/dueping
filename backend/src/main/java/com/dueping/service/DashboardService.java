package com.dueping.service;

import com.dueping.dto.dashboard.*;
import com.dueping.dto.invoice.InvoiceSummaryResponse;
import com.dueping.entity.Invoice;
import com.dueping.entity.Payment;
import com.dueping.entity.Subscription;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.repository.CustomerRepository;
import com.dueping.repository.InvoiceRepository;
import com.dueping.repository.PaymentRepository;
import com.dueping.util.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final InvoiceService invoiceService;
    private final ActivityLogService activityLogService;
    private final SubscriptionService subscriptionService;

    @Transactional
    public DashboardSummaryResponse getSummary(Long businessId) {
        invoiceService.syncOverdueStatuses(businessId);

        BigDecimal totalRevenue = safeZero(paymentRepository.sumTotalRevenueByBusinessId(businessId));
        BigDecimal totalPending = safeZero(invoiceRepository.sumPendingAmountByBusinessId(businessId));
        long totalPaidInvoices = invoiceRepository.countByBusinessIdAndStatus(businessId, InvoiceStatus.PAID);
        long totalOverdueInvoices = invoiceRepository.countOverdueByBusinessId(businessId, DateUtils.today());
        long totalCustomers = customerRepository.countByBusinessIdAndArchivedFalse(businessId);
        long totalInvoices = invoiceRepository.countActiveByBusinessId(businessId);
        long invoicesThisMonth = invoiceRepository.countCreatedInPeriod(
                businessId,
                DateUtils.startOfCurrentMonth(),
                DateUtils.startOfNextMonth()
        );
        Subscription subscription = subscriptionService.getOrCreateSubscription(businessId);
        List<ActivityLogResponse> activities = activityLogService.getRecent(businessId, 8);

        return DashboardSummaryResponse.builder()
                .totalRevenue(totalRevenue)
                .totalPendingPayments(totalPending)
                .totalPaidInvoices(totalPaidInvoices)
                .totalOverdueInvoices(totalOverdueInvoices)
                .totalCustomers(totalCustomers)
                .totalInvoices(totalInvoices)
                .invoicesThisMonth(invoicesThisMonth)
                .monthlyInvoiceLimit(subscription.getPlan().getMaxInvoicesPerMonth())
                .planCode(subscription.getPlan().getCode().name())
                .recentActivities(activities)
                .build();
    }

    @Transactional(readOnly = true)
    public RevenueOverviewResponse getRevenueOverview(Long businessId, String range) {
        String normalized = range == null ? "6m" : range.trim().toLowerCase();
        LocalDate endDate = DateUtils.today();
        boolean daily;
        LocalDate startDate;

        switch (normalized) {
            case "7d" -> {
                startDate = endDate.minusDays(6);
                daily = true;
            }
            case "30d" -> {
                startDate = endDate.minusDays(29);
                daily = true;
            }
            case "3m" -> {
                startDate = YearMonth.from(endDate).minusMonths(2).atDay(1);
                daily = false;
            }
            case "year" -> {
                startDate = LocalDate.of(endDate.getYear(), 1, 1);
                daily = false;
            }
            default -> {
                normalized = "6m";
                startDate = YearMonth.from(endDate).minusMonths(5).atDay(1);
                daily = false;
            }
        }

        List<Payment> payments = paymentRepository.findCompletedInDateRange(businessId, startDate, endDate);
        BigDecimal totalRevenue = BigDecimal.ZERO;
        List<RevenueSeriesPoint> series = new ArrayList<>();

        if (daily) {
            Map<LocalDate, BigDecimal> sums = new LinkedHashMap<>();
            Map<LocalDate, Long> counts = new LinkedHashMap<>();
            for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
                sums.put(d, BigDecimal.ZERO);
                counts.put(d, 0L);
            }
            for (Payment p : payments) {
                sums.computeIfPresent(p.getPaymentDate(), (k, v) -> v.add(p.getAmount()));
                counts.computeIfPresent(p.getPaymentDate(), (k, v) -> v + 1);
                totalRevenue = totalRevenue.add(p.getAmount());
            }
            for (LocalDate d : sums.keySet()) {
                series.add(RevenueSeriesPoint.builder()
                        .label(d.format(DAY_LABEL))
                        .period(d.toString())
                        .revenue(sums.get(d))
                        .paymentCount(counts.get(d))
                        .build());
            }
        } else {
            Map<YearMonth, BigDecimal> sums = new LinkedHashMap<>();
            Map<YearMonth, Long> counts = new LinkedHashMap<>();
            YearMonth endMonth = YearMonth.from(endDate);
            for (YearMonth m = YearMonth.from(startDate); !m.isAfter(endMonth); m = m.plusMonths(1)) {
                sums.put(m, BigDecimal.ZERO);
                counts.put(m, 0L);
            }
            for (Payment p : payments) {
                YearMonth ym = YearMonth.from(p.getPaymentDate());
                sums.computeIfPresent(ym, (k, v) -> v.add(p.getAmount()));
                counts.computeIfPresent(ym, (k, v) -> v + 1);
                totalRevenue = totalRevenue.add(p.getAmount());
            }
            for (YearMonth m : sums.keySet()) {
                series.add(RevenueSeriesPoint.builder()
                        .label(m.format(MONTH_LABEL))
                        .period(m.toString())
                        .revenue(sums.get(m))
                        .paymentCount(counts.get(m))
                        .build());
            }
        }

        return RevenueOverviewResponse.builder()
                .range(normalized)
                .startDate(startDate)
                .endDate(endDate)
                .totalRevenue(totalRevenue)
                .series(series)
                .build();
    }

    @Transactional
    public List<InvoiceSummaryResponse> getRecentInvoices(Long businessId) {
        invoiceService.syncOverdueStatuses(businessId);
        return invoiceRepository.findTop10ByBusinessIdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(invoiceService::toSummaryResponse)
                .toList();
    }

    @Transactional
    public List<PendingPaymentItemResponse> getPendingPayments(Long businessId) {
        invoiceService.syncOverdueStatuses(businessId);
        List<Invoice> pending = invoiceRepository.findPendingInvoices(
                businessId,
                List.of(InvoiceStatus.UNPAID, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.OVERDUE),
                PageRequest.of(0, 10)
        );
        return pending.stream()
                .map(inv -> PendingPaymentItemResponse.builder()
                        .invoiceId(inv.getId())
                        .invoiceNumber(inv.getInvoiceNumber())
                        .customerId(inv.getCustomer().getId())
                        .customerName(inv.getCustomer().getFullName())
                        .customerPhone(inv.getCustomer().getPhone())
                        .outstandingAmount(inv.getOutstandingAmount())
                        .totalAmount(inv.getTotalAmount())
                        .dueDate(inv.getDueDate())
                        .daysOverdue(DateUtils.daysOverdue(inv.getDueDate()))
                        .status(inv.getStatus())
                        .build())
                .toList();
    }

    private BigDecimal safeZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
