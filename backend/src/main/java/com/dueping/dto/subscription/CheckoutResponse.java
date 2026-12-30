package com.dueping.dto.subscription;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@AllArgsConstructor
public class CheckoutResponse {
    private boolean gatewayConfigured;
    private String provider;
    private String status;
    private String planCode;
    private BigDecimal amount;
    private String currency;
    private String orderId;
    private String publicKey;
    private String message;
}
