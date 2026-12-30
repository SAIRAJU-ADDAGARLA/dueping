package com.dueping.dto.dashboard;

import com.dueping.entity.enums.InvoiceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
@AllArgsConstructor
public class PendingPaymentItemResponse {
    private Long invoiceId;
    private String invoiceNumber;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private BigDecimal outstandingAmount;
    private BigDecimal totalAmount;
    private LocalDate dueDate;
    private long daysOverdue;
    private InvoiceStatus status;
}
