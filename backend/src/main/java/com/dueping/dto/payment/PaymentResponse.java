package com.dueping.dto.payment;

import com.dueping.entity.enums.PaymentMethod;
import com.dueping.entity.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder
@AllArgsConstructor
public class PaymentResponse {
    private Long id;
    private Long invoiceId;
    private String invoiceNumber;
    private Long customerId;
    private String customerName;
    private BigDecimal amount;
    private LocalDate paymentDate;
    private PaymentMethod method;
    private String transactionReference;
    private String notes;
    private PaymentStatus status;
    private String voidReason;
    private Instant voidedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
