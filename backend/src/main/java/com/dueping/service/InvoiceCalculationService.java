package com.dueping.service;

import com.dueping.dto.invoice.InvoiceItemRequest;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class InvoiceCalculationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public CalculatedInvoice calculate(
            List<InvoiceItemRequest> items,
            BigDecimal taxPercent,
            BigDecimal discountAmount
    ) {
        if (items == null || items.isEmpty()) {
            throw new BadRequestException("Invoice must contain at least one item");
        }

        BigDecimal safeTaxPercent = normalize(taxPercent);
        BigDecimal safeDiscount = normalize(discountAmount);

        if (safeTaxPercent.compareTo(BigDecimal.ZERO) < 0 || safeTaxPercent.compareTo(HUNDRED) > 0) {
            throw new BadRequestException("Tax percentage must be between 0 and 100");
        }
        if (safeDiscount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Discount cannot be negative");
        }

        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<CalculatedItem> calculatedItems = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            InvoiceItemRequest item = items.get(i);
            BigDecimal qty = normalize(item.getQuantity());
            BigDecimal unitPrice = normalize(item.getUnitPrice());
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Item quantity must be greater than zero");
            }
            if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Item unit price cannot be negative");
            }
            BigDecimal lineTotal = qty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            calculatedItems.add(new CalculatedItem(item.getDescription().trim(), qty, unitPrice, lineTotal, i));
        }

        if (safeDiscount.compareTo(subtotal) > 0) {
            throw new BadRequestException("Discount amount cannot exceed invoice subtotal");
        }

        BigDecimal taxableAmount = subtotal.subtract(safeDiscount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = taxableAmount.multiply(safeTaxPercent)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.subtract(safeDiscount).add(taxAmount)
                .setScale(2, RoundingMode.HALF_UP);

        return new CalculatedInvoice(
                subtotal,
                safeTaxPercent,
                taxAmount,
                safeDiscount,
                totalAmount,
                calculatedItems
        );
    }

    public BigDecimal calculateOutstanding(BigDecimal totalAmount, BigDecimal amountPaid) {
        BigDecimal total = normalize(totalAmount);
        BigDecimal paid = normalize(amountPaid);
        BigDecimal remaining = total.subtract(paid).setScale(2, RoundingMode.HALF_UP);
        return remaining.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : remaining;
    }

    public InvoiceStatus resolveStatus(
            boolean cancelled,
            boolean draft,
            BigDecimal totalAmount,
            BigDecimal amountPaid,
            LocalDate dueDate,
            LocalDate today
    ) {
        if (cancelled) {
            return InvoiceStatus.CANCELLED;
        }
        if (draft) {
            return InvoiceStatus.DRAFT;
        }
        BigDecimal total = normalize(totalAmount);
        BigDecimal paid = normalize(amountPaid);
        BigDecimal outstanding = calculateOutstanding(total, paid);

        if (total.compareTo(BigDecimal.ZERO) > 0 && outstanding.compareTo(BigDecimal.ZERO) == 0) {
            return InvoiceStatus.PAID;
        }
        if (dueDate != null && today != null && today.isAfter(dueDate) && outstanding.compareTo(BigDecimal.ZERO) > 0) {
            return InvoiceStatus.OVERDUE;
        }
        if (paid.compareTo(BigDecimal.ZERO) > 0 && outstanding.compareTo(BigDecimal.ZERO) > 0) {
            return InvoiceStatus.PARTIALLY_PAID;
        }
        return InvoiceStatus.UNPAID;
    }

    private BigDecimal normalize(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : value.setScale(2, RoundingMode.HALF_UP);
    }

    public record CalculatedItem(
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal,
            int sortOrder
    ) {
    }

    public record CalculatedInvoice(
            BigDecimal subtotal,
            BigDecimal taxPercent,
            BigDecimal taxAmount,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            List<CalculatedItem> items
    ) {
    }
}
