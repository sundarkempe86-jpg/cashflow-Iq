package com.expenseiq.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.*;
import com.expenseiq.model.Transaction;
import com.expenseiq.model.User;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PdfReportService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private static final Color BRAND_DARK  = new Color(17, 24, 39);
    private static final Color BRAND_INDIGO = new Color(99, 102, 241);
    private static final Color ROW_ALT     = new Color(31, 41, 55);
    private static final Color TEXT_LIGHT  = new Color(209, 213, 219);
    private static final Color RED         = new Color(239, 68, 68);
    private static final Color GREEN       = new Color(34, 197, 94);
    private static final Color YELLOW      = new Color(234, 179, 8);

    private static final Font FONT_TITLE   = new Font(Font.HELVETICA, 22, Font.BOLD,   Color.WHITE);
    private static final Font FONT_SUB     = new Font(Font.HELVETICA, 9,  Font.NORMAL, TEXT_LIGHT);
    private static final Font FONT_HEAD    = new Font(Font.HELVETICA, 8,  Font.BOLD,   Color.WHITE);
    private static final Font FONT_CELL    = new Font(Font.HELVETICA, 8,  Font.NORMAL, TEXT_LIGHT);
    private static final Font FONT_FOOT    = new Font(Font.HELVETICA, 9,  Font.BOLD,   Color.WHITE);

    public byte[] generate(User user, List<Transaction> transactions, LocalDate from, LocalDate to) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 30, 30, 30, 30);

        try {
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            doc.open();

            // ── Header ────────────────────────────────────────────────────────
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{3, 2});

            PdfPCell brandCell = new PdfPCell();
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.setBackgroundColor(BRAND_DARK);
            brandCell.setPadding(10);
            Paragraph brand = new Paragraph("💰 ExpenseIQ", FONT_TITLE);
            brandCell.addElement(brand);
            brandCell.addElement(new Paragraph("Financial Statement Report", FONT_SUB));
            header.addCell(brandCell);

            PdfPCell metaCell = new PdfPCell();
            metaCell.setBorder(Rectangle.NO_BORDER);
            metaCell.setBackgroundColor(BRAND_DARK);
            metaCell.setPadding(10);
            metaCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            metaCell.addElement(new Paragraph("User: " + user.getUsername() + " (" + user.getEmail() + ")", FONT_SUB));
            metaCell.addElement(new Paragraph("Period: " + from.format(FMT) + " – " + to.format(FMT), FONT_SUB));
            metaCell.addElement(new Paragraph("Generated: " + LocalDate.now().format(FMT), FONT_SUB));
            header.addCell(metaCell);

            doc.add(header);
            doc.add(new Paragraph(" "));

            // ── Transaction Table ─────────────────────────────────────────────
            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{2.2f, 1.5f, 2f, 4f, 1.8f, 2.5f});

            String[] cols = {"Date", "Type", "Category", "Description", "Amount", "Security"};
            for (String col : cols) {
                PdfPCell c = new PdfPCell(new Phrase(col, FONT_HEAD));
                c.setBackgroundColor(BRAND_INDIGO);
                c.setPadding(6);
                c.setBorder(Rectangle.NO_BORDER);
                table.addCell(c);
            }

            BigDecimal totalCredit = BigDecimal.ZERO;
            BigDecimal totalDebit  = BigDecimal.ZERO;
            long flaggedCount = 0;
            boolean alt = false;

            for (Transaction t : transactions) {
                Color rowBg = alt ? ROW_ALT : BRAND_DARK;
                alt = !alt;

                addCell(table, t.getTransactionDate().format(FMT), FONT_CELL, rowBg, Element.ALIGN_LEFT);

                Font typeFont = new Font(Font.HELVETICA, 8, Font.BOLD,
                    "CREDIT".equals(t.getType()) ? GREEN : RED);
                addCell(table, t.getType(), typeFont, rowBg, Element.ALIGN_CENTER);

                addCell(table, t.getCategory(), FONT_CELL, rowBg, Element.ALIGN_LEFT);
                addCell(table, t.getDescription() == null ? "" : t.getDescription(), FONT_CELL, rowBg, Element.ALIGN_LEFT);

                String amtStr = ("CREDIT".equals(t.getType()) ? "+" : "-") +
                    "$" + t.getAmount().setScale(2, java.math.RoundingMode.HALF_UP);
                Font amtFont = new Font(Font.HELVETICA, 8, Font.BOLD,
                    "CREDIT".equals(t.getType()) ? GREEN : RED);
                addCell(table, amtStr, amtFont, rowBg, Element.ALIGN_RIGHT);

                boolean flagged = "FLAGGED".equals(t.getSecurityStatus());
                Font secFont = new Font(Font.HELVETICA, 7, Font.BOLD, flagged ? YELLOW : GREEN);
                addCell(table, flagged ? "⚠ " + t.getThreatDetails() : "✔ CLEAN", secFont, rowBg, Element.ALIGN_LEFT);

                if ("CREDIT".equals(t.getType())) totalCredit = totalCredit.add(t.getAmount());
                else totalDebit = totalDebit.add(t.getAmount());
                if (flagged) flaggedCount++;
            }

            doc.add(table);
            doc.add(new Paragraph(" "));

            // ── Summary Footer ────────────────────────────────────────────────
            PdfPTable footer = new PdfPTable(4);
            footer.setWidthPercentage(100);

            BigDecimal net = totalCredit.subtract(totalDebit);
            addSummaryCell(footer, "Total Credited",  "+$" + totalCredit.setScale(2, java.math.RoundingMode.HALF_UP), GREEN);
            addSummaryCell(footer, "Total Debited",   "-$" + totalDebit.setScale(2, java.math.RoundingMode.HALF_UP),  RED);
            addSummaryCell(footer, "Net Balance",
                (net.compareTo(BigDecimal.ZERO) >= 0 ? "+$" : "-$") + net.abs().setScale(2, java.math.RoundingMode.HALF_UP),
                net.compareTo(BigDecimal.ZERO) >= 0 ? GREEN : RED);
            addSummaryCell(footer, "Flagged Entries", String.valueOf(flaggedCount), YELLOW);

            doc.add(footer);

        } catch (Exception e) {
            throw new RuntimeException("PDF generation failed", e);
        } finally {
            doc.close();
        }
        return baos.toByteArray();
    }

    private void addCell(PdfPTable table, String text, Font font, Color bg, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBackgroundColor(bg);
        c.setPadding(5);
        c.setBorder(Rectangle.NO_BORDER);
        c.setHorizontalAlignment(align);
        table.addCell(c);
    }

    private void addSummaryCell(PdfPTable table, String label, String value, Color valueColor) {
        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(ROW_ALT);
        c.setPadding(10);
        c.setBorder(Rectangle.NO_BORDER);
        c.addElement(new Paragraph(label, FONT_SUB));
        c.addElement(new Paragraph(value, new Font(Font.HELVETICA, 14, Font.BOLD, valueColor)));
        table.addCell(c);
    }
}
