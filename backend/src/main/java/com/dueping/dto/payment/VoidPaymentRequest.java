package com.dueping.dto.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VoidPaymentRequest {
    @NotBlank(message = "Please provide a reason for voiding this payment")
    @Size(max = 500, message = "Void reason must not exceed 500 characters")
    private String reason;
}
