package com.dueping.controller;

import com.dueping.dto.dashboard.DashboardSummaryResponse;
import com.dueping.dto.dashboard.PendingPaymentItemResponse;
import com.dueping.dto.dashboard.RevenueOverviewResponse;
import com.dueping.dto.invoice.InvoiceSummaryResponse;
import com.dueping.security.SecurityUtils;
import com.dueping.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> summary() {
        return ResponseEntity.ok(dashboardService.getSummary(SecurityUtils.currentBusinessId()));
    }

    @GetMapping("/revenue")
    public ResponseEntity<RevenueOverviewResponse> revenue(@RequestParam(defaultValue = "6m") String range) {
        return ResponseEntity.ok(dashboardService.getRevenueOverview(SecurityUtils.currentBusinessId(), range));
    }

    @GetMapping("/recent-invoices")
    public ResponseEntity<List<InvoiceSummaryResponse>> recentInvoices() {
        return ResponseEntity.ok(dashboardService.getRecentInvoices(SecurityUtils.currentBusinessId()));
    }

    @GetMapping("/pending-payments")
    public ResponseEntity<List<PendingPaymentItemResponse>> pendingPayments() {
        return ResponseEntity.ok(dashboardService.getPendingPayments(SecurityUtils.currentBusinessId()));
    }
}
