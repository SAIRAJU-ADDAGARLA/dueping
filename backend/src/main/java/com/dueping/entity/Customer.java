package com.dueping.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "customers", indexes = {
        @Index(name = "idx_customers_business_archived", columnList = "business_id, archived"),
        @Index(name = "idx_customers_business_name", columnList = "business_id, full_name"),
        @Index(name = "idx_customers_business_phone", columnList = "business_id, phone")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Column(name = "full_name", nullable = false, length = 160)
    private String fullName;

    @Column(name = "phone", nullable = false, length = 30)
    private String phone;

    @Column(name = "email", length = 180)
    private String email;

    @Column(name = "company_name", length = 180)
    private String companyName;

    @Column(name = "billing_address", length = 500)
    private String billingAddress;

    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "archived", nullable = false)
    @Builder.Default
    private Boolean archived = false;
}
