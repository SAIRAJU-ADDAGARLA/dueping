package com.dueping.service;

import com.dueping.dto.common.PageResponse;
import com.dueping.dto.invoice.*;
import com.dueping.dto.payment.PaymentResponse;
import com.dueping.entity.*;
import com.dueping.entity.enums.ActivityEventType;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.entity.enums.ReminderStatus;
import com.dueping.exception.BadRequestException;
import com.dueping.exception.ConflictException;
import com.dueping.exception.ResourceNotFoundException;
import com.dueping.repository.*;
import com.dueping.util.DateUtils;
import com.dueping.util.PhoneUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final BusinessRepository businessRepository;
    private final CustomerRepository customerRepository;
    private final PaymentRepository paymentRepository;
    private final ReminderLogRepository reminderLogRepository;
    private final InvoiceCalculationService calculationService;
    private final SubscriptionService subscriptionService;
    private final ActivityLogService activityLogService;

    @Transactional
    public void syncOverdueStatuses(Long businessId) {
        LocalDate today = DateUtils.today();
        List<Invoice> overdue = invoiceRepository.findNewlyOverdueByBusinessId(businessId, today);
        if (!overdue.isEmpty()) {
            for (Invoice inv : overdue) {
                inv.setStatus(InvoiceStatus.OVERDUE);
            }
            invoiceRepository.saveAll(overdue);
        }
    }

    @Transactional
    public PageResponse<InvoiceSummaryResponse> listInvoices(
            Long businessId,
            String search,
            InvoiceStatus status,
            Long customerId,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    ) {
        syncOverdueStatuses(businessId);
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "invoiceDate", "id")
        );
        Page<Invoice> result = invoiceRepository.searchInvoices(
                businessId,
                customerId,
                status,
                startDate,
                endDate,
                search != null ? search.trim() : null,
                pageable
        );
        List<InvoiceSummaryResponse> content = result.getContent().stream()
                .map(this::toSummaryResponse)
                .toList();
        return PageResponse.<InvoiceSummaryResponse>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .first(result.isFirst())
                .last(result.isLast())
                .build();
    }

    @Transactional
    public InvoiceResponse createInvoice(Long businessId, InvoiceRequest request) {
        if (request.getDueDate().isBefore(request.getInvoiceDate())) {
            throw new BadRequestException("Due date cannot be earlier than invoice date");
        }

        // Enforce subscription monthly invoice limit on backend
        subscriptionService.enforceInvoiceCreationLimit(businessId);

        Business business = businessRepository.findByIdForUpdate(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));

        Customer customer = customerRepository.findByIdAndBusinessId(request.getCustomerId(), businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        String invoiceNumber = resolveInvoiceNumber(business, request.getInvoiceNumber(), null);

        InvoiceCalculationService.CalculatedInvoice calc = calculationService.calculate(
                request.getItems(),
                request.getTaxPercent(),
                request.getDiscountAmount()
        );

        boolean isDraft = Boolean.TRUE.equals(request.getSaveAsDraft());
        InvoiceStatus status = calculationService.resolveStatus(
                false,
                isDraft,
                calc.totalAmount(),
                BigDecimal.ZERO,
                request.getDueDate(),
                DateUtils.today()
        );

        Invoice invoice = Invoice.builder()
                .business(business)
                .customer(customer)
                .invoiceNumber(invoiceNumber)
                .invoiceDate(request.getInvoiceDate())
                .dueDate(request.getDueDate())
                .subtotal(calc.subtotal())
                .taxPercent(calc.taxPercent())
                .taxAmount(calc.taxAmount())
                .discountAmount(calc.discountAmount())
                .totalAmount(calc.totalAmount())
                .amountPaid(BigDecimal.ZERO)
                .outstandingAmount(calc.totalAmount())
                .status(status)
                .notes(blankToNull(request.getNotes()))
                .paymentTerms(blankToNull(request.getPaymentTerms()) != null
                        ? request.getPaymentTerms().trim()
                        : business.getDefaultPaymentTerms())
                .build();

        for (InvoiceCalculationService.CalculatedItem item : calc.items()) {
            invoice.addItem(InvoiceItem.builder()
                    .description(item.description())
                    .quantity(item.quantity())
                    .unitPrice(item.unitPrice())
                    .lineTotal(item.lineTotal())
                    .sortOrder(item.sortOrder())
                    .build());
        }

        invoice = invoiceRepository.save(invoice);

        activityLogService.record(
                business,
                ActivityEventType.INVOICE_CREATED,
                "INVOICE",
                invoice.getId(),
                "Created invoice " + invoice.getInvoiceNumber() + " for " + customer.getFullName()
                        + " (" + business.getCurrencySymbol() + formatIndianAmount(invoice.getTotalAmount()) + ")"
        );

        return toDetailResponse(business, invoice);
    }

    @Transactional
    public InvoiceResponse getInvoice(Long businessId, Long invoiceId) {
        syncOverdueStatuses(businessId);
        Invoice invoice = invoiceRepository.findWithDetailsByIdAndBusinessId(invoiceId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        return toDetailResponse(invoice.getBusiness(), invoice);
    }

    @Transactional
    public InvoiceResponse updateInvoice(Long businessId, Long invoiceId, InvoiceRequest request) {
        if (request.getDueDate().isBefore(request.getInvoiceDate())) {
            throw new BadRequestException("Due date cannot be earlier than invoice date");
        }

        Invoice invoice = invoiceRepository.findByIdAndBusinessIdForUpdate(invoiceId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Cancelled invoices cannot be edited");
        }

        Customer customer = customerRepository.findByIdAndBusinessId(request.getCustomerId(), businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        Business business = invoice.getBusiness();
        if (request.getInvoiceNumber() != null && !request.getInvoiceNumber().isBlank()) {
            String candidate = request.getInvoiceNumber().trim();
            if (!candidate.equalsIgnoreCase(invoice.getInvoiceNumber())) {
                if (invoiceRepository.existsByBusinessIdAndInvoiceNumberIgnoreCaseAndIdNot(businessId, candidate, invoiceId)) {
                    throw new ConflictException("Invoice number " + candidate + " is already in use");
                }
                invoice.setInvoiceNumber(candidate);
            }
        }

        InvoiceCalculationService.CalculatedInvoice calc = calculationService.calculate(
                request.getItems(),
                request.getTaxPercent(),
                request.getDiscountAmount()
        );

        BigDecimal completedPaid = paymentRepository.sumCompletedByInvoiceId(invoiceId);
        if (completedPaid == null) {
            completedPaid = BigDecimal.ZERO;
        }
        if (calc.totalAmount().compareTo(completedPaid) < 0) {
            throw new BadRequestException("Invoice total cannot be lower than payments already received ("
                    + business.getCurrencySymbol() + formatIndianAmount(completedPaid) + ")");
        }

        boolean isDraft = Boolean.TRUE.equals(request.getSaveAsDraft()) && completedPaid.compareTo(BigDecimal.ZERO) == 0;
        BigDecimal outstanding = calculationService.calculateOutstanding(calc.totalAmount(), completedPaid);
        InvoiceStatus newStatus = calculationService.resolveStatus(
                false,
                isDraft,
                calc.totalAmount(),
                completedPaid,
                request.getDueDate(),
                DateUtils.today()
        );

        invoice.setCustomer(customer);
        invoice.setInvoiceDate(request.getInvoiceDate());
        invoice.setDueDate(request.getDueDate());
        invoice.setSubtotal(calc.subtotal());
        invoice.setTaxPercent(calc.taxPercent());
        invoice.setTaxAmount(calc.taxAmount());
        invoice.setDiscountAmount(calc.discountAmount());
        invoice.setTotalAmount(calc.totalAmount());
        invoice.setAmountPaid(completedPaid);
        invoice.setOutstandingAmount(outstanding);
        invoice.setStatus(newStatus);
        invoice.setNotes(blankToNull(request.getNotes()));
        invoice.setPaymentTerms(blankToNull(request.getPaymentTerms()));

        invoice.clearItems();
        invoiceRepository.flush();
        for (InvoiceCalculationService.CalculatedItem item : calc.items()) {
            invoice.addItem(InvoiceItem.builder()
                    .description(item.description())
                    .quantity(item.quantity())
                    .unitPrice(item.unitPrice())
                    .lineTotal(item.lineTotal())
                    .sortOrder(item.sortOrder())
                    .build());
        }

        invoice = invoiceRepository.save(invoice);

        activityLogService.record(
                business,
                ActivityEventType.INVOICE_UPDATED,
                "INVOICE",
                invoice.getId(),
                "Updated invoice " + invoice.getInvoiceNumber()
        );

        return toDetailResponse(business, invoice);
    }

    @Transactional
    public void deleteOrCancelInvoice(Long businessId, Long invoiceId) {
        Invoice invoice = invoiceRepository.findByIdAndBusinessIdForUpdate(invoiceId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.DRAFT) {
            invoiceRepository.delete(invoice);
            activityLogService.record(
                    invoice.getBusiness(),
                    ActivityEventType.INVOICE_CANCELLED,
                    "INVOICE",
                    invoiceId,
                    "Deleted draft invoice " + invoice.getInvoiceNumber()
            );
            return;
        }

        BigDecimal completedPaid = paymentRepository.sumCompletedByInvoiceId(invoiceId);
        if (completedPaid != null && completedPaid.compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Cannot cancel an invoice that has completed payments. Void the payments first.");
        }

        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setOutstandingAmount(BigDecimal.ZERO);
        invoice.setCancelledAt(Instant.now());
        invoiceRepository.save(invoice);

        activityLogService.record(
                invoice.getBusiness(),
                ActivityEventType.INVOICE_CANCELLED,
                "INVOICE",
                invoice.getId(),
                "Cancelled invoice " + invoice.getInvoiceNumber()
        );
    }

    @Transactional
    public InvoiceReminderResponse logWhatsAppReminder(Long businessId, Long invoiceId, InvoiceReminderRequest request) {
        Invoice invoice = invoiceRepository.findWithDetailsByIdAndBusinessId(invoiceId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Cannot send a reminder for a cancelled invoice");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getOutstandingAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("This invoice is already paid in full");
        }

        Business business = invoice.getBusiness();
        Customer customer = invoice.getCustomer();
        String phone = PhoneUtils.normalizeForWhatsApp(customer.getPhone());
        if (phone.isBlank()) {
            throw new BadRequestException("Customer does not have a valid phone number for WhatsApp reminders");
        }

        String message = (request != null && request.getMessage() != null && !request.getMessage().isBlank())
                ? request.getMessage().trim()
                : buildDefaultReminderMessage(business, invoice);

        ReminderLog log = ReminderLog.builder()
                .business(business)
                .invoice(invoice)
                .customer(customer)
                .channel("WHATSAPP_CLICK_TO_CHAT")
                .recipientPhone(customer.getPhone())
                .messageContent(message)
                .status(ReminderStatus.INITIATED)
                .build();
        log = reminderLogRepository.save(log);

        activityLogService.record(
                business,
                ActivityEventType.REMINDER_INITIATED,
                "INVOICE",
                invoice.getId(),
                "Opened WhatsApp reminder for invoice " + invoice.getInvoiceNumber() + " (" + customer.getFullName() + ")"
        );

        String whatsappUrl = buildWhatsAppUrl(customer.getPhone(), message);
        return InvoiceReminderResponse.builder()
                .logId(log.getId())
                .whatsappUrl(whatsappUrl)
                .recipientPhone(customer.getPhone())
                .messageContent(message)
                .status(ReminderStatus.INITIATED)
                .note("WhatsApp click-to-chat opened. Message delivery must be completed and confirmed by you in WhatsApp.")
                .createdAt(log.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public Invoice getInvoiceEntityForPdf(Long businessId, Long invoiceId) {
        return invoiceRepository.findWithDetailsByIdAndBusinessId(invoiceId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
    }

    public String buildDefaultReminderMessage(Business business, Invoice invoice) {
        String symbol = business.getCurrencySymbol() != null ? business.getCurrencySymbol() : "₹";
        return "Hello " + invoice.getCustomer().getFullName() + ",\n\n"
                + "This is a friendly reminder regarding your invoice " + invoice.getInvoiceNumber()
                + " for " + symbol + formatIndianAmount(invoice.getOutstandingAmount()) + ".\n\n"
                + "The payment due date was " + DateUtils.formatDisplay(invoice.getDueDate()) + ".\n\n"
                + "Please complete the payment at your convenience.\n\n"
                + "Thank you,\n" + business.getName();
    }

    public String buildWhatsAppUrl(String rawPhone, String message) {
        String normalized = PhoneUtils.normalizeForWhatsApp(rawPhone);
        String encoded = URLEncoder.encode(message, StandardCharsets.UTF_8).replace("+", "%20");
        return "https://wa.me/" + normalized + "?text=" + encoded;
    }

    public InvoiceSummaryResponse toSummaryResponse(Invoice inv) {
        return InvoiceSummaryResponse.builder()
                .id(inv.getId())
                .invoiceNumber(inv.getInvoiceNumber())
                .customerId(inv.getCustomer().getId())
                .customerName(inv.getCustomer().getFullName())
                .customerCompany(inv.getCustomer().getCompanyName())
                .customerPhone(inv.getCustomer().getPhone())
                .invoiceDate(inv.getInvoiceDate())
                .dueDate(inv.getDueDate())
                .totalAmount(inv.getTotalAmount())
                .amountPaid(inv.getAmountPaid())
                .outstandingAmount(inv.getOutstandingAmount())
                .status(inv.getStatus())
                .daysOverdue(isPendingStatus(inv.getStatus()) ? DateUtils.daysOverdue(inv.getDueDate()) : 0)
                .createdAt(inv.getCreatedAt())
                .build();
    }

    private InvoiceResponse toDetailResponse(Business business, Invoice inv) {
        List<InvoiceItemResponse> items = inv.getItems().stream()
                .map(i -> InvoiceItemResponse.builder()
                        .id(i.getId())
                        .description(i.getDescription())
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .lineTotal(i.getLineTotal())
                        .sortOrder(i.getSortOrder())
                        .build())
                .toList();

        List<PaymentResponse> payments = paymentRepository
                .findByBusinessIdAndInvoiceIdOrderByPaymentDateDescIdDesc(business.getId(), inv.getId())
                .stream()
                .map(p -> PaymentResponse.builder()
                        .id(p.getId())
                        .invoiceId(inv.getId())
                        .invoiceNumber(inv.getInvoiceNumber())
                        .customerId(p.getCustomer().getId())
                        .customerName(p.getCustomer().getFullName())
                        .amount(p.getAmount())
                        .paymentDate(p.getPaymentDate())
                        .method(p.getMethod())
                        .transactionReference(p.getTransactionReference())
                        .notes(p.getNotes())
                        .status(p.getStatus())
                        .voidReason(p.getVoidReason())
                        .voidedAt(p.getVoidedAt())
                        .createdAt(p.getCreatedAt())
                        .updatedAt(p.getUpdatedAt())
                        .build())
                .toList();

        List<ReminderLogResponse> reminders = reminderLogRepository
                .findByBusinessIdAndInvoiceIdOrderByCreatedAtDesc(business.getId(), inv.getId())
                .stream()
                .map(r -> ReminderLogResponse.builder()
                        .id(r.getId())
                        .channel(r.getChannel())
                        .recipientPhone(r.getRecipientPhone())
                        .messageContent(r.getMessageContent())
                        .status(r.getStatus())
                        .createdAt(r.getCreatedAt())
                        .build())
                .toList();

        String defaultMessage = buildDefaultReminderMessage(business, inv);
        String waUrl = inv.getOutstandingAmount().compareTo(BigDecimal.ZERO) > 0 && inv.getStatus() != InvoiceStatus.CANCELLED
                ? buildWhatsAppUrl(inv.getCustomer().getPhone(), defaultMessage)
                : null;

        return InvoiceResponse.builder()
                .id(inv.getId())
                .invoiceNumber(inv.getInvoiceNumber())
                .customerId(inv.getCustomer().getId())
                .customerName(inv.getCustomer().getFullName())
                .customerCompany(inv.getCustomer().getCompanyName())
                .customerPhone(inv.getCustomer().getPhone())
                .customerEmail(inv.getCustomer().getEmail())
                .customerAddress(inv.getCustomer().getBillingAddress())
                .invoiceDate(inv.getInvoiceDate())
                .dueDate(inv.getDueDate())
                .subtotal(inv.getSubtotal())
                .taxPercent(inv.getTaxPercent())
                .taxAmount(inv.getTaxAmount())
                .discountAmount(inv.getDiscountAmount())
                .totalAmount(inv.getTotalAmount())
                .amountPaid(inv.getAmountPaid())
                .outstandingAmount(inv.getOutstandingAmount())
                .status(inv.getStatus())
                .daysOverdue(isPendingStatus(inv.getStatus()) ? DateUtils.daysOverdue(inv.getDueDate()) : 0)
                .notes(inv.getNotes())
                .paymentTerms(inv.getPaymentTerms())
                .items(items)
                .payments(payments)
                .reminders(reminders)
                .defaultReminderMessage(defaultMessage)
                .whatsappUrl(waUrl)
                .cancelledAt(inv.getCancelledAt())
                .createdAt(inv.getCreatedAt())
                .updatedAt(inv.getUpdatedAt())
                .build();
    }

    private String resolveInvoiceNumber(Business business, String requested, Long excludeId) {
        if (requested != null && !requested.isBlank()) {
            String candidate = requested.trim();
            boolean exists = excludeId == null
                    ? invoiceRepository.existsByBusinessIdAndInvoiceNumberIgnoreCase(business.getId(), candidate)
                    : invoiceRepository.existsByBusinessIdAndInvoiceNumberIgnoreCaseAndIdNot(business.getId(), candidate, excludeId);
            if (exists) {
                throw new ConflictException("Invoice number " + candidate + " already exists for your business");
            }
            return candidate;
        }
        String prefix = (business.getInvoicePrefix() == null || business.getInvoicePrefix().isBlank())
                ? "INV"
                : business.getInvoicePrefix().trim().toUpperCase();
        long seq = business.getNextInvoiceSeq() != null ? business.getNextInvoiceSeq() : 1L;
        String candidate;
        do {
            candidate = String.format("%s-%04d", prefix, seq);
            seq++;
        } while (invoiceRepository.existsByBusinessIdAndInvoiceNumberIgnoreCase(business.getId(), candidate));
        business.setNextInvoiceSeq(seq);
        businessRepository.save(business);
        return candidate;
    }

    private boolean isPendingStatus(InvoiceStatus status) {
        return status == InvoiceStatus.UNPAID
                || status == InvoiceStatus.PARTIALLY_PAID
                || status == InvoiceStatus.OVERDUE;
    }

    private String formatIndianAmount(BigDecimal value) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.of("en", "IN"));
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return nf.format(value != null ? value : BigDecimal.ZERO);
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
