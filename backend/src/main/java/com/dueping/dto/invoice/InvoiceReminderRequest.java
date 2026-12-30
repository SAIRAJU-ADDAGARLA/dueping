package com.dueping.dto.invoice;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InvoiceReminderRequest {
    @Size(max = 2000, message = "Reminder message must not exceed 2000 characters")
    private String message;
}
