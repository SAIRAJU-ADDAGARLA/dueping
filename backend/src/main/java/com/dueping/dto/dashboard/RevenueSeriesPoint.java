package com.dueping.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@AllArgsConstructor
public class RevenueSeriesPoint {
    private String label;
    private String period;
    private BigDecimal revenue;
    private long paymentCount;
}
