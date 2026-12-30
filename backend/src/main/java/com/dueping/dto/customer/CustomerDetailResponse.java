package com.dueping.dto.customer;

import com.dueping.dto.invoice.InvoiceSummaryResponse;
import com.dueping.dto.payment.PaymentResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class CustomerDetailResponse {
    private CustomerResponse customer;
    private List<InvoiceSummaryResponse> invoices;
    private List<PaymentResponse> payments;
}
