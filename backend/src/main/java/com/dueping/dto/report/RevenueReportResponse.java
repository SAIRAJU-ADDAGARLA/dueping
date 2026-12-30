package com.dueping.dto.report;

import com.dueping.dto.dashboard.RevenueSeriesPoint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class RevenueReportResponse {
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalCollected;
    private BigDecimal totalInvoiced;
    private BigDecimal totalPending;
    private long invoiceCount;
    private long paymentCount;
    private List<RevenueSeriesPoint> revenueTrend;
    private List<MonthlyInvoiceReportItem> monthlyInvoices;
    private List<CustomerPaymentReportItem> customerPayments;
}
