package com.dueping.dto.subscription;

import com.dueping.entity.enums.PlanCode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@AllArgsConstructor
public class SubscriptionPlanResponse {
    private Long id;
    private PlanCode code;
    private String name;
    private String description;
    private BigDecimal monthlyPrice;
    private String currency;
    private Integer maxInvoicesPerMonth;
    private Integer maxCustomers;
    private boolean pdfEnabled;
    private boolean whatsappEnabled;
    private boolean reportsEnabled;
    private boolean csvExportEnabled;
    private boolean customBrandingEnabled;
}
