package com.dueping.entity;

import com.dueping.entity.enums.PlanCode;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "subscription_plans", uniqueConstraints = {
        @UniqueConstraint(name = "uk_subscription_plans_code", columnNames = "code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionPlan extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "code", nullable = false, length = 30)
    private PlanCode code;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "description", length = 400)
    private String description;

    @Column(name = "monthly_price", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal monthlyPrice = BigDecimal.ZERO;

    @Column(name = "currency", nullable = false, length = 10)
    @Builder.Default
    private String currency = "INR";

    @Column(name = "max_invoices_per_month")
    private Integer maxInvoicesPerMonth;

    @Column(name = "max_customers")
    private Integer maxCustomers;

    @Column(name = "pdf_enabled", nullable = false)
    @Builder.Default
    private Boolean pdfEnabled = true;

    @Column(name = "whatsapp_enabled", nullable = false)
    @Builder.Default
    private Boolean whatsappEnabled = true;

    @Column(name = "reports_enabled", nullable = false)
    @Builder.Default
    private Boolean reportsEnabled = true;

    @Column(name = "csv_export_enabled", nullable = false)
    @Builder.Default
    private Boolean csvExportEnabled = false;

    @Column(name = "custom_branding_enabled", nullable = false)
    @Builder.Default
    private Boolean customBrandingEnabled = false;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private Boolean active = true;
}
