package com.dueping.controller;

import com.dueping.dto.report.OverdueReportResponse;
import com.dueping.dto.report.PaymentsReportResponse;
import com.dueping.dto.report.RevenueReportResponse;
import com.dueping.security.SecurityUtils;
import com.dueping.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/revenue")
    public ResponseEntity<RevenueReportResponse> revenueReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(reportService.getRevenueReport(SecurityUtils.currentBusinessId(), startDate, endDate));
    }

    @GetMapping("/overdue")
    public ResponseEntity<OverdueReportResponse> overdueReport() {
        return ResponseEntity.ok(reportService.getOverdueReport(SecurityUtils.currentBusinessId()));
    }

    @GetMapping("/payments")
    public ResponseEntity<PaymentsReportResponse> paymentsReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(reportService.getPaymentsReport(SecurityUtils.currentBusinessId(), startDate, endDate));
    }

    @GetMapping("/invoices/export")
    public ResponseEntity<byte[]> exportInvoicesCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        byte[] csvBytes = reportService.exportInvoicesCsv(SecurityUtils.currentBusinessId(), startDate, endDate);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("dueping-invoices.csv").build());
        return ResponseEntity.ok().headers(headers).body(csvBytes);
    }
}
