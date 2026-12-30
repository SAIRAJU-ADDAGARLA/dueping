package com.dueping.dto.report;

import com.dueping.dto.dashboard.PendingPaymentItemResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class OverdueReportResponse {
    private long totalOverdueInvoices;
    private BigDecimal totalOverdueAmount;
    private List<PendingPaymentItemResponse> invoices;
}
