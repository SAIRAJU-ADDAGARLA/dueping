package com.dueping.dto.report;

import com.dueping.dto.payment.PaymentResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Getter
@Builder
@AllArgsConstructor
public class PaymentsReportResponse {
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalAmount;
    private long paymentCount;
    private Map<String, BigDecimal> byMethod;
    private List<PaymentResponse> payments;
}
