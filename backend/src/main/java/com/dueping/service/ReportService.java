package com.dueping.service;

import com.dueping.dto.dashboard.PendingPaymentItemResponse;
import com.dueping.dto.dashboard.RevenueSeriesPoint;
import com.dueping.dto.payment.PaymentResponse;
import com.dueping.dto.report.*;
import com.dueping.entity.Invoice;
import com.dueping.entity.Payment;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.repository.InvoiceRepository;
import com.dueping.repository.PaymentRepository;
import com.dueping.util.CsvUtils;
import com.dueping.util.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceService invoiceService;
    private final PaymentService paymentService;
    private final SubscriptionService subscriptionService;

    @Transactional
    public RevenueReportResponse getRevenueReport(Long businessId, LocalDate startDate, LocalDate endDate) {
        invoiceService.syncOverdueStatuses(businessId);
        LocalDate end = endDate != null ? endDate : DateUtils.today();
        LocalDate start = startDate != null ? startDate : YearMonth.from(end).minusMonths(5).atDay(1);

        List<Invoice> invoices = invoiceRepository.findByBusinessIdAndDateRange(businessId, start, end);
        List<Payment> payments = paymentRepository.findCompletedInDateRange(businessId, start, end);

        BigDecimal totalInvoiced = BigDecimal.ZERO;
        BigDecimal totalPending = BigDecimal.ZERO;
        long activeInvoiceCount = 0;

        Map<YearMonth, MonthlyAccumulator> monthly = new LinkedHashMap<>();
        for (YearMonth m = YearMonth.from(start); !m.isAfter(YearMonth.from(end)); m = m.plusMonths(1)) {
            monthly.put(m, new MonthlyAccumulator());
        }

        Map<Long, CustomerAccumulator> byCustomer = new LinkedHashMap<>();

        for (Invoice inv : invoices) {
            if (inv.getStatus() == InvoiceStatus.DRAFT || inv.getStatus() == InvoiceStatus.CANCELLED) {
                continue;
            }
            activeInvoiceCount++;
            totalInvoiced = totalInvoiced.add(inv.getTotalAmount());
            totalPending = totalPending.add(inv.getOutstandingAmount());

            YearMonth ym = YearMonth.from(inv.getInvoiceDate());
            MonthlyAccumulator mAcc = monthly.computeIfAbsent(ym, k -> new MonthlyAccumulator());
            mAcc.invoiceCount++;
            mAcc.invoicedAmount = mAcc.invoicedAmount.add(inv.getTotalAmount());
            mAcc.outstandingAmount = mAcc.outstandingAmount.add(inv.getOutstandingAmount());

            Long cid = inv.getCustomer().getId();
            CustomerAccumulator cAcc = byCustomer.computeIfAbsent(
                    cid, k -> new CustomerAccumulator(cid, inv.getCustomer().getFullName(), inv.getCustomer().getPhone())
            );
            cAcc.invoiceCount++;
            cAcc.totalBilled = cAcc.totalBilled.add(inv.getTotalAmount());
            cAcc.totalPaid = cAcc.totalPaid.add(inv.getAmountPaid());
            cAcc.outstandingAmount = cAcc.outstandingAmount.add(inv.getOutstandingAmount());
        }

        BigDecimal totalCollected = BigDecimal.ZERO;
        for (Payment p : payments) {
            totalCollected = totalCollected.add(p.getAmount());
            YearMonth ym = YearMonth.from(p.getPaymentDate());
            MonthlyAccumulator mAcc = monthly.computeIfAbsent(ym, k -> new MonthlyAccumulator());
            mAcc.collectedAmount = mAcc.collectedAmount.add(p.getAmount());
            mAcc.paymentCount++;
        }

        List<RevenueSeriesPoint> trend = monthly.entrySet().stream()
                .map(e -> RevenueSeriesPoint.builder()
                        .period(e.getKey().toString())
                        .label(e.getKey().format(MONTH_LABEL))
                        .revenue(e.getValue().collectedAmount)
                        .paymentCount(e.getValue().paymentCount)
                        .build())
                .toList();

        List<MonthlyInvoiceReportItem> monthlyItems = monthly.entrySet().stream()
                .map(e -> MonthlyInvoiceReportItem.builder()
                        .month(e.getKey().toString())
                        .label(e.getKey().format(MONTH_LABEL))
                        .invoiceCount(e.getValue().invoiceCount)
                        .invoicedAmount(e.getValue().invoicedAmount)
                        .collectedAmount(e.getValue().collectedAmount)
                        .outstandingAmount(e.getValue().outstandingAmount)
                        .build())
                .toList();

        List<CustomerPaymentReportItem> customerItems = byCustomer.values().stream()
                .sorted(Comparator.comparing((CustomerAccumulator a) -> a.totalBilled).reversed())
                .map(a -> CustomerPaymentReportItem.builder()
                        .customerId(a.customerId)
                        .customerName(a.customerName)
                        .phone(a.phone)
                        .invoiceCount(a.invoiceCount)
                        .totalBilled(a.totalBilled)
                        .totalPaid(a.totalPaid)
                        .outstandingAmount(a.outstandingAmount)
                        .build())
                .toList();

        return RevenueReportResponse.builder()
                .startDate(start)
                .endDate(end)
                .totalCollected(totalCollected)
                .totalInvoiced(totalInvoiced)
                .totalPending(totalPending)
                .invoiceCount(activeInvoiceCount)
                .paymentCount(payments.size())
                .revenueTrend(trend)
                .monthlyInvoices(monthlyItems)
                .customerPayments(customerItems)
                .build();
    }

    @Transactional
    public OverdueReportResponse getOverdueReport(Long businessId) {
        invoiceService.syncOverdueStatuses(businessId);
        List<Invoice> overdue = invoiceRepository.findOverdueInvoices(businessId, DateUtils.today());
        BigDecimal totalAmount = overdue.stream()
                .map(Invoice::getOutstandingAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PendingPaymentItemResponse> items = overdue.stream()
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

        return OverdueReportResponse.builder()
                .totalOverdueInvoices(items.size())
                .totalOverdueAmount(totalAmount)
                .invoices(items)
                .build();
    }

    @Transactional(readOnly = true)
    public PaymentsReportResponse getPaymentsReport(Long businessId, LocalDate startDate, LocalDate endDate) {
        LocalDate end = endDate != null ? endDate : DateUtils.today();
        LocalDate start = startDate != null ? startDate : end.minusDays(29);

        List<Payment> payments = paymentRepository.findCompletedInDateRange(businessId, start, end);
        BigDecimal total = BigDecimal.ZERO;
        Map<String, BigDecimal> byMethod = new LinkedHashMap<>();

        for (Payment p : payments) {
            total = total.add(p.getAmount());
            String key = p.getMethod().name();
            byMethod.put(key, byMethod.getOrDefault(key, BigDecimal.ZERO).add(p.getAmount()));
        }

        List<PaymentResponse> responses = payments.stream()
                .map(paymentService::toResponse)
                .toList();

        return PaymentsReportResponse.builder()
                .startDate(start)
                .endDate(end)
                .totalAmount(total)
                .paymentCount(payments.size())
                .byMethod(byMethod)
                .payments(responses)
                .build();
    }

    @Transactional
    public byte[] exportInvoicesCsv(Long businessId, LocalDate startDate, LocalDate endDate) {
        subscriptionService.enforceCsvExportAllowed(businessId);
        invoiceService.syncOverdueStatuses(businessId);

        LocalDate end = endDate != null ? endDate : DateUtils.today();
        LocalDate start = startDate != null ? startDate : YearMonth.from(end).minusMonths(11).atDay(1);

        List<Invoice> invoices = invoiceRepository.findByBusinessIdAndDateRange(businessId, start, end);
        StringBuilder sb = new StringBuilder();
        sb.append("Invoice Number,Customer Name,Phone,Invoice Date,Due Date,Subtotal,Discount,Tax,Total,Amount Paid,Outstanding,Status\n");

        for (Invoice inv : invoices) {
            sb.append(CsvUtils.escape(inv.getInvoiceNumber())).append(',')
                    .append(CsvUtils.escape(inv.getCustomer().getFullName())).append(',')
                    .append(CsvUtils.escape(inv.getCustomer().getPhone())).append(',')
                    .append(CsvUtils.escape(DateUtils.formatDisplay(inv.getInvoiceDate()))).append(',')
                    .append(CsvUtils.escape(DateUtils.formatDisplay(inv.getDueDate()))).append(',')
                    .append(inv.getSubtotal()).append(',')
                    .append(inv.getDiscountAmount()).append(',')
                    .append(inv.getTaxAmount()).append(',')
                    .append(inv.getTotalAmount()).append(',')
                    .append(inv.getAmountPaid()).append(',')
                    .append(inv.getOutstandingAmount()).append(',')
                    .append(CsvUtils.escape(inv.getStatus().name()))
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static final class MonthlyAccumulator {
        long invoiceCount = 0;
        long paymentCount = 0;
        BigDecimal invoicedAmount = BigDecimal.ZERO;
        BigDecimal collectedAmount = BigDecimal.ZERO;
        BigDecimal outstandingAmount = BigDecimal.ZERO;
    }

    private static final class CustomerAccumulator {
        final Long customerId;
        final String customerName;
        final String phone;
        long invoiceCount = 0;
        BigDecimal totalBilled = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal outstandingAmount = BigDecimal.ZERO;

        CustomerAccumulator(Long customerId, String customerName, String phone) {
            this.customerId = customerId;
            this.customerName = customerName;
            this.phone = phone;
        }
    }
}
