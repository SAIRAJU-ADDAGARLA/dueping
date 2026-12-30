package com.dueping.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class DashboardSummaryResponse {
    private BigDecimal totalRevenue;
    private BigDecimal totalPendingPayments;
    private long totalPaidInvoices;
    private long totalOverdueInvoices;
    private long totalCustomers;
    private long totalInvoices;
    private long invoicesThisMonth;
    private Integer monthlyInvoiceLimit;
    private String planCode;
    private List<ActivityLogResponse> recentActivities;
}
