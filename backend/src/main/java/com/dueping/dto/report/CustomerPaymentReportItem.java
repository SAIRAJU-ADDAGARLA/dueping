package com.dueping.dto.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@AllArgsConstructor
public class CustomerPaymentReportItem {
    private Long customerId;
    private String customerName;
    private String phone;
    private long invoiceCount;
    private BigDecimal totalBilled;
    private BigDecimal totalPaid;
    private BigDecimal outstandingAmount;
}
