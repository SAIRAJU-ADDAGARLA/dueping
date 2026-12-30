package com.dueping.service;

import com.dueping.entity.Business;
import com.dueping.entity.Customer;
import com.dueping.entity.Invoice;
import com.dueping.entity.InvoiceItem;
import com.dueping.util.DateUtils;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Base64;
import java.util.Locale;

@Service
public class InvoicePdfService {

    private static final Color NAVY = new Color(15, 23, 42);
    private static final Color BLUE = new Color(37, 99, 235);
    private static final Color SLATE = new Color(71, 85, 105);
    private static final Color LIGHT_BG = new Color(248, 250, 252);
    private static final Color BORDER = new Color(226, 232, 240);
    private static final Color PAID_GREEN = new Color(22, 163, 74);
    private static final Color OVERDUE_RED = new Color(220, 38, 38);
    private static final Color PENDING_ORANGE = new Color(234, 88, 12);

    public byte[] generateInvoicePdf(Invoice invoice) {
        Business business = invoice.getBusiness();
        Customer customer = invoice.getCustomer();
        String currencyLabel = resolvePdfCurrencyLabel(business.getCurrency());

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, NAVY);
            Font bizTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, NAVY);
            Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, NAVY);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, SLATE);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, NAVY);
            Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, SLATE);
            Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, NAVY);
            Font grandTotalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BLUE);

            // Top Header Table
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{60f, 40f});

            PdfPCell brandCell = new PdfPCell();
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.setPaddingBottom(16);

            Image logo = tryLoadLogo(business.getLogoUrl());
            if (logo != null) {
                logo.scaleToFit(120, 44);
                brandCell.addElement(logo);
                Paragraph spacer = new Paragraph(" ");
                spacer.setLeading(4);
                brandCell.addElement(spacer);
            }

            Paragraph bizName = new Paragraph(safe(business.getName()), bizTitleFont);
            brandCell.addElement(bizName);

            if (hasText(business.getAddress())) {
                brandCell.addElement(new Paragraph(business.getAddress(), mutedFont));
            }
            if (hasText(business.getPhone())) {
                brandCell.addElement(new Paragraph("Phone: " + business.getPhone(), mutedFont));
            }
            if (hasText(business.getEmail())) {
                brandCell.addElement(new Paragraph("Email: " + business.getEmail(), mutedFont));
            }
            if (hasText(business.getGstNumber())) {
                brandCell.addElement(new Paragraph("GSTIN: " + business.getGstNumber(), mutedFont));
            }
            header.addCell(brandCell);

            PdfPCell invoiceMetaCell = new PdfPCell();
            invoiceMetaCell.setBorder(Rectangle.NO_BORDER);
            invoiceMetaCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            invoiceMetaCell.setPaddingBottom(16);

            Paragraph invTitle = new Paragraph("INVOICE", titleFont);
            invTitle.setAlignment(Element.ALIGN_RIGHT);
            invoiceMetaCell.addElement(invTitle);

            Paragraph invNum = new Paragraph(safe(invoice.getInvoiceNumber()), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BLUE));
            invNum.setAlignment(Element.ALIGN_RIGHT);
            invoiceMetaCell.addElement(invNum);

            Paragraph invDate = new Paragraph("Invoice Date: " + DateUtils.formatDisplay(invoice.getInvoiceDate()), bodyFont);
            invDate.setAlignment(Element.ALIGN_RIGHT);
            invDate.setSpacingBefore(6);
            invoiceMetaCell.addElement(invDate);

            Paragraph dueDate = new Paragraph("Due Date: " + DateUtils.formatDisplay(invoice.getDueDate()), bodyFont);
            dueDate.setAlignment(Element.ALIGN_RIGHT);
            invoiceMetaCell.addElement(dueDate);

            Color statusColor = switch (invoice.getStatus()) {
                case PAID -> PAID_GREEN;
                case OVERDUE -> OVERDUE_RED;
                case UNPAID, PARTIALLY_PAID -> PENDING_ORANGE;
                default -> SLATE;
            };
            Paragraph statusPara = new Paragraph("Status: " + invoice.getStatus().name().replace('_', ' '),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, statusColor));
            statusPara.setAlignment(Element.ALIGN_RIGHT);
            statusPara.setSpacingBefore(4);
            invoiceMetaCell.addElement(statusPara);

            header.addCell(invoiceMetaCell);
            doc.add(header);

            // Divider bar
            PdfPTable accentBar = new PdfPTable(1);
            accentBar.setWidthPercentage(100);
            PdfPCell barCell = new PdfPCell();
            barCell.setBackgroundColor(BLUE);
            barCell.setFixedHeight(3f);
            barCell.setBorder(Rectangle.NO_BORDER);
            accentBar.addCell(barCell);
            accentBar.setSpacingAfter(16);
            doc.add(accentBar);

            // Bill To card
            PdfPTable billTo = new PdfPTable(2);
            billTo.setWidthPercentage(100);
            billTo.setWidths(new float[]{55f, 45f});
            billTo.setSpacingAfter(18);

            PdfPCell leftBill = new PdfPCell();
            leftBill.setBackgroundColor(LIGHT_BG);
            leftBill.setBorderColor(BORDER);
            leftBill.setPadding(12);
            leftBill.addElement(new Paragraph("BILL TO", labelFont));
            Paragraph custName = new Paragraph(safe(customer.getFullName()), headingFont);
            custName.setSpacingBefore(4);
            leftBill.addElement(custName);
            if (hasText(customer.getCompanyName())) {
                leftBill.addElement(new Paragraph(customer.getCompanyName(), bodyFont));
            }
            if (hasText(customer.getBillingAddress())) {
                leftBill.addElement(new Paragraph(customer.getBillingAddress(), mutedFont));
            }
            if (hasText(customer.getPhone())) {
                leftBill.addElement(new Paragraph("Phone: " + customer.getPhone(), mutedFont));
            }
            if (hasText(customer.getEmail())) {
                leftBill.addElement(new Paragraph("Email: " + customer.getEmail(), mutedFont));
            }
            billTo.addCell(leftBill);

            PdfPCell rightSummary = new PdfPCell();
            rightSummary.setBackgroundColor(LIGHT_BG);
            rightSummary.setBorderColor(BORDER);
            rightSummary.setPadding(12);
            rightSummary.addElement(new Paragraph("PAYMENT SUMMARY", labelFont));
            rightSummary.addElement(new Paragraph("Total Amount: " + formatMoney(currencyLabel, invoice.getTotalAmount()), bodyFont));
            rightSummary.addElement(new Paragraph("Amount Paid: " + formatMoney(currencyLabel, invoice.getAmountPaid()), bodyFont));
            Paragraph dueLine = new Paragraph("Balance Due: " + formatMoney(currencyLabel, invoice.getOutstandingAmount()),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11,
                            invoice.getOutstandingAmount().compareTo(BigDecimal.ZERO) > 0 ? OVERDUE_RED : PAID_GREEN));
            dueLine.setSpacingBefore(4);
            rightSummary.addElement(dueLine);
            billTo.addCell(rightSummary);

            doc.add(billTo);

            // Line items table
            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{50f, 12f, 19f, 19f});
            table.setSpacingAfter(14);

            addHeaderCell(table, "DESCRIPTION", Element.ALIGN_LEFT, tableHeaderFont);
            addHeaderCell(table, "QTY", Element.ALIGN_RIGHT, tableHeaderFont);
            addHeaderCell(table, "UNIT PRICE", Element.ALIGN_RIGHT, tableHeaderFont);
            addHeaderCell(table, "AMOUNT", Element.ALIGN_RIGHT, tableHeaderFont);

            boolean alt = false;
            for (InvoiceItem item : invoice.getItems()) {
                Color bg = alt ? LIGHT_BG : Color.WHITE;
                addBodyCell(table, safe(item.getDescription()), Element.ALIGN_LEFT, bodyFont, bg);
                addBodyCell(table, stripTrailingZeros(item.getQuantity()), Element.ALIGN_RIGHT, bodyFont, bg);
                addBodyCell(table, formatMoney(currencyLabel, item.getUnitPrice()), Element.ALIGN_RIGHT, bodyFont, bg);
                addBodyCell(table, formatMoney(currencyLabel, item.getLineTotal()), Element.ALIGN_RIGHT, bodyFont, bg);
                alt = !alt;
            }
            doc.add(table);

            // Totals section aligned right
            PdfPTable totalsWrapper = new PdfPTable(2);
            totalsWrapper.setWidthPercentage(100);
            totalsWrapper.setWidths(new float[]{55f, 45f});

            PdfPCell spacerCell = new PdfPCell(new Phrase(""));
            spacerCell.setBorder(Rectangle.NO_BORDER);
            totalsWrapper.addCell(spacerCell);

            PdfPTable totals = new PdfPTable(2);
            totals.setWidthPercentage(100);
            totals.setWidths(new float[]{52f, 48f});

            addTotalRow(totals, "Subtotal", formatMoney(currencyLabel, invoice.getSubtotal()), bodyFont, bodyFont, false);
            if (invoice.getDiscountAmount() != null && invoice.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
                addTotalRow(totals, "Discount", "- " + formatMoney(currencyLabel, invoice.getDiscountAmount()), bodyFont, bodyFont, false);
            }
            if (invoice.getTaxAmount() != null && invoice.getTaxAmount().compareTo(BigDecimal.ZERO) > 0) {
                String taxLabel = "Tax (" + stripTrailingZeros(invoice.getTaxPercent()) + "%)";
                addTotalRow(totals, taxLabel, formatMoney(currencyLabel, invoice.getTaxAmount()), bodyFont, bodyFont, false);
            }
            addTotalRow(totals, "Grand Total", formatMoney(currencyLabel, invoice.getTotalAmount()), totalFont, grandTotalFont, true);
            addTotalRow(totals, "Amount Paid", formatMoney(currencyLabel, invoice.getAmountPaid()), bodyFont, bodyFont, false);
            addTotalRow(totals, "Outstanding", formatMoney(currencyLabel, invoice.getOutstandingAmount()), totalFont, totalFont, true);

            PdfPCell totalsCell = new PdfPCell(totals);
            totalsCell.setBorder(Rectangle.NO_BORDER);
            totalsWrapper.addCell(totalsCell);
            doc.add(totalsWrapper);

            // Notes / Terms / Payment instructions
            if (hasText(business.getPaymentInstructions()) || hasText(invoice.getPaymentTerms()) || hasText(invoice.getNotes())) {
                PdfPTable footerInfo = new PdfPTable(1);
                footerInfo.setWidthPercentage(100);
                footerInfo.setSpacingBefore(22);

                PdfPCell infoCell = new PdfPCell();
                infoCell.setBackgroundColor(LIGHT_BG);
                infoCell.setBorderColor(BORDER);
                infoCell.setPadding(12);

                if (hasText(business.getPaymentInstructions())) {
                    infoCell.addElement(new Paragraph("PAYMENT INSTRUCTIONS", labelFont));
                    infoCell.addElement(new Paragraph(business.getPaymentInstructions(), bodyFont));
                }
                if (hasText(invoice.getPaymentTerms())) {
                    Paragraph pt = new Paragraph("PAYMENT TERMS", labelFont);
                    pt.setSpacingBefore(hasText(business.getPaymentInstructions()) ? 8 : 0);
                    infoCell.addElement(pt);
                    infoCell.addElement(new Paragraph(invoice.getPaymentTerms(), mutedFont));
                }
                if (hasText(invoice.getNotes())) {
                    Paragraph np = new Paragraph("NOTES", labelFont);
                    np.setSpacingBefore(8);
                    infoCell.addElement(np);
                    infoCell.addElement(new Paragraph(invoice.getNotes(), mutedFont));
                }
                footerInfo.addCell(infoCell);
                doc.add(footerInfo);
            }

            // Thank you footer
            String footerText = hasText(business.getInvoiceFooterMessage())
                    ? business.getInvoiceFooterMessage()
                    : "Thank you for your business!";
            Paragraph thanks = new Paragraph(footerText, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, NAVY));
            thanks.setAlignment(Element.ALIGN_CENTER);
            thanks.setSpacingBefore(26);
            doc.add(thanks);

            Paragraph generatedBy = new Paragraph("Generated with DuePing  |  " + safe(business.getName()), mutedFont);
            generatedBy.setAlignment(Element.ALIGN_CENTER);
            generatedBy.setSpacingBefore(4);
            doc.add(generatedBy);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate PDF invoice", ex);
        }
    }

    private void addHeaderCell(PdfPTable table, String text, int align, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(NAVY);
        cell.setHorizontalAlignment(align);
        cell.setPadding(8);
        cell.setBorderColor(NAVY);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, int align, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setHorizontalAlignment(align);
        cell.setPadding(8);
        cell.setBorderColor(BORDER);
        table.addCell(cell);
    }

    private void addTotalRow(PdfPTable table, String label, String value, Font labelFont, Font valFont, boolean highlight) {
        Color bg = highlight ? LIGHT_BG : Color.WHITE;
        PdfPCell l = new PdfPCell(new Phrase(label, labelFont));
        l.setBackgroundColor(bg);
        l.setBorder(Rectangle.BOTTOM);
        l.setBorderColor(BORDER);
        l.setPadding(6);

        PdfPCell v = new PdfPCell(new Phrase(value, valFont));
        v.setBackgroundColor(bg);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setBorder(Rectangle.BOTTOM);
        v.setBorderColor(BORDER);
        v.setPadding(6);

        table.addCell(l);
        table.addCell(v);
    }

    private Image tryLoadLogo(String logoUrl) {
        if (!hasText(logoUrl) || !logoUrl.startsWith("data:image/")) {
            return null;
        }
        try {
            int commaIdx = logoUrl.indexOf(',');
            if (commaIdx < 0) {
                return null;
            }
            byte[] decoded = Base64.getDecoder().decode(logoUrl.substring(commaIdx + 1));
            return Image.getInstance(decoded);
        } catch (Exception ex) {
            return null;
        }
    }

    private String resolvePdfCurrencyLabel(String currency) {
        if (currency == null || currency.isBlank() || "INR".equalsIgnoreCase(currency)) {
            return "Rs.";
        }
        return currency.toUpperCase();
    }

    private String formatMoney(String label, BigDecimal amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.of("en", "IN"));
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return label + " " + nf.format(amount != null ? amount : BigDecimal.ZERO);
    }

    private String stripTrailingZeros(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
