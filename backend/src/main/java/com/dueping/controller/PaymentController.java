package com.dueping.controller;

import com.dueping.dto.common.PageResponse;
import com.dueping.dto.payment.PaymentRequest;
import com.dueping.dto.payment.PaymentResponse;
import com.dueping.dto.payment.PaymentUpdateRequest;
import com.dueping.dto.payment.VoidPaymentRequest;
import com.dueping.entity.enums.PaymentMethod;
import com.dueping.entity.enums.PaymentStatus;
import com.dueping.security.SecurityUtils;
import com.dueping.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<PageResponse<PaymentResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long invoiceId,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) PaymentMethod method,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(paymentService.listPayments(
                SecurityUtils.currentBusinessId(), search, invoiceId, customerId, method, status, startDate, endDate, page, size
        ));
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> record(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.recordPayment(SecurityUtils.currentBusinessId(), request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPayment(SecurityUtils.currentBusinessId(), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PaymentResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody PaymentUpdateRequest request
    ) {
        return ResponseEntity.ok(paymentService.updatePayment(SecurityUtils.currentBusinessId(), id, request));
    }

    @PostMapping("/{id}/void")
    public ResponseEntity<PaymentResponse> voidPayment(
            @PathVariable Long id,
            @Valid @RequestBody VoidPaymentRequest request
    ) {
        return ResponseEntity.ok(paymentService.voidPayment(SecurityUtils.currentBusinessId(), id, request));
    }
}
