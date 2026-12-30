package com.dueping.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class RevenueOverviewResponse {
    private String range;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalRevenue;
    private List<RevenueSeriesPoint> series;
}
