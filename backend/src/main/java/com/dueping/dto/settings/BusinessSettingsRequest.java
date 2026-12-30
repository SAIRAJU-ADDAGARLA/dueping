package com.dueping.dto.settings;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BusinessSettingsRequest {

    @NotBlank(message = "Business name is required")
    @Size(max = 180, message = "Business name must not exceed 180 characters")
    private String name;

    @NotBlank(message = "Owner name is required")
    @Size(max = 120, message = "Owner name must not exceed 120 characters")
    private String ownerName;

    @Email(message = "Please enter a valid email address")
    @Size(max = 180, message = "Email must not exceed 180 characters")
    private String email;

    @Size(max = 30, message = "Phone number must not exceed 30 characters")
    private String phone;

    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Size(max = 255, message = "Website must not exceed 255 characters")
    private String website;

    @Size(max = 350000, message = "Logo payload is too large (max ~250KB)")
    private String logoUrl;

    @NotBlank(message = "Invoice prefix is required")
    @Pattern(regexp = "^[A-Za-z0-9_-]{1,12}$", message = "Invoice prefix can contain letters, numbers, hyphens, and underscores (max 12 chars)")
    private String invoicePrefix;

    @Size(max = 500, message = "Default payment terms must not exceed 500 characters")
    private String defaultPaymentTerms;

    @NotBlank(message = "Currency is required")
    @Size(max = 10, message = "Currency code must not exceed 10 characters")
    private String currency;

    @Size(max = 10, message = "Currency symbol must not exceed 10 characters")
    private String currencySymbol;

    @Size(max = 500, message = "Invoice footer message must not exceed 500 characters")
    private String invoiceFooterMessage;

    @Size(max = 30, message = "GST number must not exceed 30 characters")
    private String gstNumber;

    @Size(max = 500, message = "Payment instructions must not exceed 500 characters")
    private String paymentInstructions;
}
