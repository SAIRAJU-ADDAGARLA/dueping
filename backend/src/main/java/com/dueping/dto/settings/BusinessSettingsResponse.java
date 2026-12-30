package com.dueping.dto.settings;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class BusinessSettingsResponse {
    private Long id;
    private String name;
    private String ownerName;
    private String email;
    private String phone;
    private String address;
    private String website;
    private String logoUrl;
    private String invoicePrefix;
    private Long nextInvoiceSeq;
    private String defaultPaymentTerms;
    private String currency;
    private String currencySymbol;
    private String invoiceFooterMessage;
    private String gstNumber;
    private String paymentInstructions;
}
