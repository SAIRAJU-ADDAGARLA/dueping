package com.dueping.dto.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@AllArgsConstructor
public class MonthlyInvoiceReportItem {
    private String month;
    private String label;
    private long invoiceCount;
    private BigDecimal invoicedAmount;
    private BigDecimal collectedAmount;
    private BigDecimal outstandingAmount;
}
