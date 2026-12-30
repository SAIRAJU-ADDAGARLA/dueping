package com.dueping.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "businesses", uniqueConstraints = {
        @UniqueConstraint(name = "uk_businesses_owner_user", columnNames = "owner_user_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Business extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private User ownerUser;

    @Column(name = "name", nullable = false, length = 180)
    private String name;

    @Column(name = "owner_name", nullable = false, length = 120)
    private String ownerName;

    @Column(name = "email", length = 180)
    private String email;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "address", length = 500)
    private String address;

    @Column(name = "website", length = 255)
    private String website;

    @Lob
    @Column(name = "logo_url", columnDefinition = "LONGTEXT")
    private String logoUrl;

    @Column(name = "invoice_prefix", nullable = false, length = 20)
    @Builder.Default
    private String invoicePrefix = "INV";

    @Column(name = "next_invoice_seq", nullable = false)
    @Builder.Default
    private Long nextInvoiceSeq = 1L;

    @Column(name = "default_payment_terms", length = 500)
    private String defaultPaymentTerms;

    @Column(name = "currency", nullable = false, length = 10)
    @Builder.Default
    private String currency = "INR";

    @Column(name = "currency_symbol", nullable = false, length = 10)
    @Builder.Default
    private String currencySymbol = "₹";

    @Column(name = "invoice_footer_message", length = 500)
    private String invoiceFooterMessage;

    @Column(name = "gst_number", length = 30)
    private String gstNumber;

    @Column(name = "payment_instructions", length = 500)
    private String paymentInstructions;

    @OneToOne(mappedBy = "business", fetch = FetchType.LAZY)
    private Subscription subscription;
}
