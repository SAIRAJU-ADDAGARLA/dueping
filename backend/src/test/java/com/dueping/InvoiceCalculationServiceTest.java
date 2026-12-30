package com.dueping;

import com.dueping.dto.invoice.InvoiceItemRequest;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.exception.BadRequestException;
import com.dueping.service.InvoiceCalculationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InvoiceCalculationServiceTest {

    private InvoiceCalculationService service;

    @BeforeEach
    void setUp() {
        service = new InvoiceCalculationService();
    }

    @Test
    void calculatesSubtotalDiscountTaxAndTotalAccurately() {
        List<InvoiceItemRequest> items = List.of(
                new InvoiceItemRequest("AC Gas Refill", new BigDecimal("2"), new BigDecimal("1500.00")),
                new InvoiceItemRequest("Service Charge", new BigDecimal("1"), new BigDecimal("500.00"))
        );

        var calc = service.calculate(items, new BigDecimal("18"), new BigDecimal("500.00"));

        assertEquals(new BigDecimal("3500.00"), calc.subtotal());
        assertEquals(new BigDecimal("500.00"), calc.discountAmount());
        // Taxable = 3500 - 500 = 3000; Tax 18% = 540; Total = 3540
        assertEquals(new BigDecimal("540.00"), calc.taxAmount());
        assertEquals(new BigDecimal("3540.00"), calc.totalAmount());
        assertEquals(new BigDecimal("3000.00"), calc.items().get(0).lineTotal());
        assertEquals(new BigDecimal("500.00"), calc.items().get(1).lineTotal());
    }

    @Test
    void rejectsDiscountExceedingSubtotal() {
        List<InvoiceItemRequest> items = List.of(
                new InvoiceItemRequest("Repair", new BigDecimal("1"), new BigDecimal("1000.00"))
        );
        assertThrows(BadRequestException.class, () ->
                service.calculate(items, BigDecimal.ZERO, new BigDecimal("1200.00"))
        );
    }

    @Test
    void resolvesStatusesCorrectly() {
        LocalDate today = LocalDate.of(2026, 12, 30);
        LocalDate future = today.plusDays(5);
        LocalDate past = today.minusDays(2);

        assertEquals(InvoiceStatus.DRAFT,
                service.resolveStatus(false, true, new BigDecimal("5000"), BigDecimal.ZERO, future, today));
        assertEquals(InvoiceStatus.CANCELLED,
                service.resolveStatus(true, false, new BigDecimal("5000"), BigDecimal.ZERO, past, today));
        assertEquals(InvoiceStatus.UNPAID,
                service.resolveStatus(false, false, new BigDecimal("5000"), BigDecimal.ZERO, future, today));
        assertEquals(InvoiceStatus.PARTIALLY_PAID,
                service.resolveStatus(false, false, new BigDecimal("5000"), new BigDecimal("2000"), future, today));
        assertEquals(InvoiceStatus.PAID,
                service.resolveStatus(false, false, new BigDecimal("5000"), new BigDecimal("5000"), past, today));
        assertEquals(InvoiceStatus.OVERDUE,
                service.resolveStatus(false, false, new BigDecimal("5000"), new BigDecimal("2000"), past, today));
    }

    @Test
    void calculatesOutstandingBalanceWithoutNegativeValues() {
        assertEquals(new BigDecimal("3000.00"),
                service.calculateOutstanding(new BigDecimal("5000.00"), new BigDecimal("2000.00")));
        assertEquals(new BigDecimal("0.00"),
                service.calculateOutstanding(new BigDecimal("5000.00"), new BigDecimal("5000.00")));
    }
}
