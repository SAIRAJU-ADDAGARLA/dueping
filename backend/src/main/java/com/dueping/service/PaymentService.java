package com.dueping.service;

import com.dueping.dto.common.PageResponse;
import com.dueping.dto.payment.PaymentRequest;
import com.dueping.dto.payment.PaymentResponse;
import com.dueping.dto.payment.PaymentUpdateRequest;
import com.dueping.dto.payment.VoidPaymentRequest;
import com.dueping.entity.Invoice;
import com.dueping.entity.Payment;
import com.dueping.entity.enums.ActivityEventType;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.entity.enums.PaymentMethod;
import com.dueping.entity.enums.PaymentStatus;
import com.dueping.exception.BadRequestException;
import com.dueping.exception.ResourceNotFoundException;
import com.dueping.repository.InvoiceRepository;
import com.dueping.repository.PaymentRepository;
import com.dueping.util.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceCalculationService calculationService;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> listPayments(
            Long businessId,
            String search,
            Long invoiceId,
            Long customerId,
            PaymentMethod method,
            PaymentStatus status,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "paymentDate", "id")
        );
        Page<Payment> result = paymentRepository.searchPayments(
                businessId,
                invoiceId,
                customerId,
                method,
                status,
                startDate,
                endDate,
                search != null ? search.trim() : null,
                pageable
        );
        List<PaymentResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();
        return PageResponse.<PaymentResponse>builder()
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
    public PaymentResponse recordPayment(Long businessId, PaymentRequest request) {
        Invoice invoice = invoiceRepository.findByIdAndBusinessIdForUpdate(request.getInvoiceId(), businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException("Cannot record a payment against a cancelled invoice");
        }
        if (invoice.getStatus() == InvoiceStatus.DRAFT) {
            throw new BadRequestException("Issue the draft invoice before recording a payment");
        }

        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be greater than zero");
        }

        BigDecimal currentPaid = safeZero(paymentRepository.sumCompletedByInvoiceId(invoice.getId()));
        BigDecimal currentOutstanding = calculationService.calculateOutstanding(invoice.getTotalAmount(), currentPaid);

        if (currentOutstanding.compareTo(BigDecimal.ZERO) == 0) {
            throw new BadRequestException("This invoice is already paid in full");
        }
        if (amount.compareTo(currentOutstanding) > 0) {
            throw new BadRequestException(
                    "Payment amount exceeds the remaining balance of "
                            + invoice.getBusiness().getCurrencySymbol() + currentOutstanding.toPlainString()
            );
        }

        Payment payment = Payment.builder()
                .business(invoice.getBusiness())
                .invoice(invoice)
                .customer(invoice.getCustomer())
                .amount(amount)
                .paymentDate(request.getPaymentDate())
                .method(request.getMethod())
                .transactionReference(blankToNull(request.getTransactionReference()))
                .notes(blankToNull(request.getNotes()))
                .status(PaymentStatus.COMPLETED)
                .build();
        payment = paymentRepository.save(payment);

        recalculateInvoiceBalance(invoice);

        activityLogService.record(
                invoice.getBusiness(),
                ActivityEventType.PAYMENT_RECEIVED,
                "PAYMENT",
                payment.getId(),
                "Recorded payment of " + invoice.getBusiness().getCurrencySymbol() + amount.toPlainString()
                        + " for invoice " + invoice.getInvoiceNumber() + " (" + request.getMethod().name() + ")"
        );

        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long businessId, Long paymentId) {
        Payment payment = paymentRepository.findWithDetailsByIdAndBusinessId(paymentId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        return toResponse(payment);
    }

    @Transactional
    public PaymentResponse updatePayment(Long businessId, Long paymentId, PaymentUpdateRequest request) {
        Payment payment = paymentRepository.findWithDetailsByIdAndBusinessId(paymentId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        if (payment.getStatus() == PaymentStatus.VOIDED) {
            throw new BadRequestException("Voided payments cannot be edited");
        }

        Invoice invoice = invoiceRepository.findByIdAndBusinessIdForUpdate(payment.getInvoice().getId(), businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        BigDecimal newAmount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (newAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be greater than zero");
        }

        BigDecimal currentPaid = safeZero(paymentRepository.sumCompletedByInvoiceId(invoice.getId()));
        BigDecimal paidWithoutThis = currentPaid.subtract(payment.getAmount());
        BigDecimal maxAllowed = invoice.getTotalAmount().subtract(paidWithoutThis).setScale(2, RoundingMode.HALF_UP);
        if (newAmount.compareTo(maxAllowed) > 0) {
            throw new BadRequestException(
                    "Updated payment amount exceeds invoice balance (maximum allowed: "
                            + invoice.getBusiness().getCurrencySymbol() + maxAllowed.toPlainString() + ")"
            );
        }

        payment.setAmount(newAmount);
        payment.setPaymentDate(request.getPaymentDate());
        payment.setMethod(request.getMethod());
        payment.setTransactionReference(blankToNull(request.getTransactionReference()));
        payment.setNotes(blankToNull(request.getNotes()));
        payment = paymentRepository.save(payment);

        recalculateInvoiceBalance(invoice);

        activityLogService.record(
                invoice.getBusiness(),
                ActivityEventType.PAYMENT_UPDATED,
                "PAYMENT",
                payment.getId(),
                "Updated payment #" + payment.getId() + " on invoice " + invoice.getInvoiceNumber()
        );

        return toResponse(payment);
    }

    @Transactional
    public PaymentResponse voidPayment(Long businessId, Long paymentId, VoidPaymentRequest request) {
        Payment payment = paymentRepository.findWithDetailsByIdAndBusinessId(paymentId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        if (payment.getStatus() == PaymentStatus.VOIDED) {
            throw new BadRequestException("This payment has already been voided");
        }

        Invoice invoice = invoiceRepository.findByIdAndBusinessIdForUpdate(payment.getInvoice().getId(), businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        payment.setStatus(PaymentStatus.VOIDED);
        payment.setVoidReason(request.getReason().trim());
        payment.setVoidedAt(Instant.now());
        payment = paymentRepository.save(payment);

        recalculateInvoiceBalance(invoice);

        activityLogService.record(
                invoice.getBusiness(),
                ActivityEventType.PAYMENT_VOIDED,
                "PAYMENT",
                payment.getId(),
                "Voided payment of " + invoice.getBusiness().getCurrencySymbol() + payment.getAmount().toPlainString()
                        + " on invoice " + invoice.getInvoiceNumber() + " — " + payment.getVoidReason()
        );

        return toResponse(payment);
    }

    private void recalculateInvoiceBalance(Invoice invoice) {
        paymentRepository.flush();
        BigDecimal totalPaid = safeZero(paymentRepository.sumCompletedByInvoiceId(invoice.getId()));
        BigDecimal outstanding = calculationService.calculateOutstanding(invoice.getTotalAmount(), totalPaid);
        InvoiceStatus newStatus = calculationService.resolveStatus(
                invoice.getStatus() == InvoiceStatus.CANCELLED,
                invoice.getStatus() == InvoiceStatus.DRAFT,
                invoice.getTotalAmount(),
                totalPaid,
                invoice.getDueDate(),
                DateUtils.today()
        );
        invoice.setAmountPaid(totalPaid);
        invoice.setOutstandingAmount(outstanding);
        invoice.setStatus(newStatus);
        invoiceRepository.save(invoice);
    }

    private BigDecimal safeZero(BigDecimal val) {
        return val == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : val.setScale(2, RoundingMode.HALF_UP);
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    public PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .invoiceId(p.getInvoice().getId())
                .invoiceNumber(p.getInvoice().getInvoiceNumber())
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
                .build();
    }
}
