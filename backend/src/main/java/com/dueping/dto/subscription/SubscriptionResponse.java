package com.dueping.dto.subscription;

import com.dueping.entity.enums.BillingPeriod;
import com.dueping.entity.enums.SubscriptionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Builder
@AllArgsConstructor
public class SubscriptionResponse {
    private Long id;
    private SubscriptionStatus status;
    private BillingPeriod billingPeriod;
    private LocalDate startDate;
    private LocalDate endDate;
    private String provider;
    private long invoicesUsedThisMonth;
    private SubscriptionPlanResponse plan;
}
