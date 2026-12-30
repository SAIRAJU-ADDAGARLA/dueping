package com.dueping.dto.invoice;

import com.dueping.dto.payment.PaymentResponse;
import com.dueping.entity.enums.InvoiceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class InvoiceResponse {
    private Long id;
    private String invoiceNumber;
    private Long customerId;
    private String customerName;
    private String customerCompany;
    private String customerPhone;
    private String customerEmail;
    private String customerAddress;
    private LocalDate invoiceDate;
    private LocalDate dueDate;
    private BigDecimal subtotal;
    private BigDecimal taxPercent;
    private BigDecimal taxAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;
    private BigDecimal outstandingAmount;
    private InvoiceStatus status;
    private long daysOverdue;
    private String notes;
    private String paymentTerms;
    private List<InvoiceItemResponse> items;
    private List<PaymentResponse> payments;
    private List<ReminderLogResponse> reminders;
    private String defaultReminderMessage;
    private String whatsappUrl;
    private Instant cancelledAt;
    private Instant createdAt;
    private Instant updatedAt;
}
