package com.dueping.dto.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CustomerRequest {

    @NotBlank(message = "Customer name is required")
    @Size(max = 160, message = "Full name must not exceed 160 characters")
    private String fullName;

    @NotBlank(message = "Phone number is required")
    @Size(min = 7, max = 30, message = "Please enter a valid phone number")
    private String phone;

    @Email(message = "Please enter a valid email address")
    @Size(max = 180, message = "Email must not exceed 180 characters")
    private String email;

    @Size(max = 180, message = "Company name must not exceed 180 characters")
    private String companyName;

    @Size(max = 500, message = "Billing address must not exceed 500 characters")
    private String billingAddress;

    @Size(max = 1000, message = "Notes must not exceed 1000 characters")
    private String notes;
}
