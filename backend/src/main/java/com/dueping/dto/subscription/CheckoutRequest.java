package com.dueping.dto.subscription;

import com.dueping.entity.enums.BillingPeriod;
import com.dueping.entity.enums.PlanCode;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckoutRequest {
    @NotNull(message = "Plan code is required")
    private PlanCode planCode;

    private BillingPeriod billingPeriod = BillingPeriod.MONTHLY;
}
