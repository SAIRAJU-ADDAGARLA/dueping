package com.dueping.dto.customer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
public class CustomerResponse {
    private Long id;
    private String fullName;
    private String phone;
    private String email;
    private String companyName;
    private String billingAddress;
    private String notes;
    private boolean archived;
    private long totalInvoices;
    private BigDecimal totalBilled;
    private BigDecimal totalPaid;
    private BigDecimal outstandingBalance;
    private Instant createdAt;
    private Instant updatedAt;
}
