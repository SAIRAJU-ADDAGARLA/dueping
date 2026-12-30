package com.dueping;

import com.dueping.entity.Business;
import com.dueping.entity.Customer;
import com.dueping.entity.Invoice;
import com.dueping.entity.InvoiceItem;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.service.InvoicePdfService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InvoicePdfServiceTest {

    @Test
    void generatesValidPdfBytes() {
        InvoicePdfService pdfService = new InvoicePdfService();

        Business biz = Business.builder()
                .name("Sharma Cooling Services")
                .ownerName("Rajesh Sharma")
                .phone("+91 9876543210")
                .email("billing@sharmacooling.in")
                .address("MG Road, Bengaluru")
                .currency("INR")
                .currencySymbol("₹")
                .paymentInstructions("UPI: sharma@upi")
                .invoiceFooterMessage("Thank you for choosing us!")
                .build();

        Customer cust = Customer.builder()
                .fullName("Amit Verma")
                .phone("+91 9123456789")
                .email("amit@example.com")
                .billingAddress("Indiranagar, Bengaluru")
                .build();

        InvoiceItem item = InvoiceItem.builder()
                .description("Split AC Servicing")
                .quantity(new BigDecimal("2.00"))
                .unitPrice(new BigDecimal("1000.00"))
                .lineTotal(new BigDecimal("2000.00"))
                .sortOrder(0)
                .build();

        Invoice invoice = Invoice.builder()
                .business(biz)
                .customer(cust)
                .invoiceNumber("INV-0001")
                .invoiceDate(LocalDate.of(2026, 12, 1))
                .dueDate(LocalDate.of(2026, 12, 16))
                .subtotal(new BigDecimal("2000.00"))
                .taxPercent(new BigDecimal("18.00"))
                .taxAmount(new BigDecimal("360.00"))
                .discountAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("2360.00"))
                .amountPaid(new BigDecimal("1000.00"))
                .outstandingAmount(new BigDecimal("1360.00"))
                .status(InvoiceStatus.PARTIALLY_PAID)
                .items(List.of(item))
                .build();

        byte[] pdf = pdfService.generateInvoicePdf(invoice);
        assertNotNull(pdf);
        assertTrue(pdf.length > 500, "Generated PDF should have substantial content");
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }
}
