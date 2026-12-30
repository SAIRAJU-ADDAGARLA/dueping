package com.dueping.controller;

import com.dueping.dto.common.ApiMessageResponse;
import com.dueping.dto.common.PageResponse;
import com.dueping.dto.invoice.*;
import com.dueping.entity.Invoice;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.security.SecurityUtils;
import com.dueping.service.InvoicePdfService;
import com.dueping.service.InvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final InvoicePdfService invoicePdfService;

    @GetMapping
    public ResponseEntity<PageResponse<InvoiceSummaryResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(invoiceService.listInvoices(
                SecurityUtils.currentBusinessId(), search, status, customerId, startDate, endDate, page, size
        ));
    }

    @PostMapping
    public ResponseEntity<InvoiceResponse> create(@Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(invoiceService.createInvoice(SecurityUtils.currentBusinessId(), request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.getInvoice(SecurityUtils.currentBusinessId(), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InvoiceResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody InvoiceRequest request
    ) {
        return ResponseEntity.ok(invoiceService.updateInvoice(SecurityUtils.currentBusinessId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiMessageResponse> deleteOrCancel(@PathVariable Long id) {
        invoiceService.deleteOrCancelInvoice(SecurityUtils.currentBusinessId(), id);
        return ResponseEntity.ok(new ApiMessageResponse("Invoice removed or cancelled successfully"));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        Invoice invoice = invoiceService.getInvoiceEntityForPdf(SecurityUtils.currentBusinessId(), id);
        byte[] pdfBytes = invoicePdfService.generateInvoicePdf(invoice);
        String filename = invoice.getInvoiceNumber().replaceAll("[^A-Za-z0-9._-]", "_") + ".pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    @PostMapping("/{id}/reminder")
    public ResponseEntity<InvoiceReminderResponse> sendReminder(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) InvoiceReminderRequest request
    ) {
        return ResponseEntity.ok(invoiceService.logWhatsAppReminder(
                SecurityUtils.currentBusinessId(), id, request
        ));
    }
}
