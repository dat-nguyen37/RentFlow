package com.rentflow.infrastructure.pdf;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.PdfRenderPort;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OpenPdfRenderAdapter implements PdfRenderPort {

    private static final List<String> UNICODE_FONT_CANDIDATES = List.of(
            "C:\\Windows\\Fonts\\arial.ttf",
            "C:\\Windows\\Fonts\\tahoma.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/System/Library/Fonts/Supplemental/Arial.ttf"
    );

    @Override
    public byte[] render(String templateName, Map<String, Object> variables) {
        return switch (templateName) {
            case "contract" -> renderContractPdf(variables);
            case "termination" -> renderTerminationPdf(variables);
            case "invoice" -> renderInvoicePdf(variables);
            default -> throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Không hỗ trợ mẫu tài liệu PDF: " + templateName
            );
        };
    }

    private byte[] renderContractPdf(Map<String, Object> vars) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            BaseFont baseFont = resolveBaseFont();
            Font titleFont = new Font(baseFont, 15, Font.BOLD, new Color(6, 95, 70));
            Font subHeaderFont = new Font(baseFont, 10, Font.BOLD, Color.DARK_GRAY);
            Font sectionFont = new Font(baseFont, 11, Font.BOLD, new Color(15, 23, 42));
            Font bodyFont = new Font(baseFont, 10, Font.NORMAL, Color.BLACK);
            Font boldFont = new Font(baseFont, 10, Font.BOLD, Color.BLACK);
            Font smallFont = new Font(baseFont, 8.5f, Font.ITALIC, Color.DARK_GRAY);

            Paragraph header = new Paragraph("CONG HOA XA HOI CHU NGHIA VIET NAM\nDoc lap - Tu do - Hanh phuc", subHeaderFont);
            header.setAlignment(Element.ALIGN_CENTER);
            doc.add(header);

            Paragraph title = new Paragraph("\nHOP DONG THUE PHONG TRO DIEN TU", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);

            Paragraph codeLine = new Paragraph("Ma hop dong: " + str(vars.get("contractCode")) + "\n\n", bodyFont);
            codeLine.setAlignment(Element.ALIGN_CENTER);
            doc.add(codeLine);

            // Parties
            doc.add(new Paragraph("1. THONG TIN CAC BEN", sectionFont));
            PdfPTable partiesTable = new PdfPTable(2);
            partiesTable.setWidthPercentage(100);
            partiesTable.setSpacingBefore(6);
            partiesTable.setSpacingAfter(10);
            addInfoCell(partiesTable, "BEN CHO THUE (BEN A):\n"
                    + "Ho ten: " + str(vars.get("landlordName")) + "\n"
                    + "Dien thoai: " + str(vars.get("landlordPhone")) + "\n"
                    + "Email: " + str(vars.get("landlordEmail")), bodyFont);
            addInfoCell(partiesTable, "BEN THUE PHONG (BEN B):\n"
                    + "Ho ten: " + str(vars.get("tenantName")) + "\n"
                    + "Dien thoai: " + str(vars.get("tenantPhone")) + "\n"
                    + "Email: " + str(vars.get("tenantEmail")), bodyFont);
            doc.add(partiesTable);

            // Room & Financial terms
            doc.add(new Paragraph("2. THONG TIN PHONG & DIEU KHOAN TAI CHINH", sectionFont));
            PdfPTable termsTable = new PdfPTable(2);
            termsTable.setWidthPercentage(100);
            termsTable.setSpacingBefore(6);
            termsTable.setSpacingAfter(10);
            addKeyValueRow(termsTable, "Khu tro / Dia chi", str(vars.get("buildingName")) + " - " + str(vars.get("buildingAddress")), boldFont, bodyFont);
            addKeyValueRow(termsTable, "So phong / Dien tich", "Phong " + str(vars.get("roomNumber")) + " (" + str(vars.get("areaSqm")) + " m2)", boldFont, bodyFont);
            addKeyValueRow(termsTable, "Thoi han thue", "Tu " + str(vars.get("startDate")) + " den " + str(vars.get("endDate")), boldFont, bodyFont);
            addKeyValueRow(termsTable, "Gia thue hang thang", formatVnd(vars.get("monthlyRent")) + " (Dong vao ngay " + str(vars.get("paymentDay")) + " hang thang)", boldFont, bodyFont);
            addKeyValueRow(termsTable, "Tien dat coc hop dong", formatVnd(vars.get("depositAmount")), boldFont, bodyFont);
            addKeyValueRow(termsTable, "Tru coc giu cho da dong", formatVnd(vars.get("holdDepositDeducted")), boldFont, bodyFont);
            addKeyValueRow(termsTable, "Tien coc con phai dong", formatVnd(vars.get("depositRemainingDue")), boldFont, bodyFont);
            doc.add(termsTable);

            // Handover assets
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> assets = (List<Map<String, Object>>) vars.getOrDefault("assets", List.of());
            if (!assets.isEmpty()) {
                doc.add(new Paragraph("3. DANH MUC TAI SAN BAN GIAO", sectionFont));
                PdfPTable assetTable = new PdfPTable(new float[]{4f, 1.2f, 2f, 2.5f});
                assetTable.setWidthPercentage(100);
                assetTable.setSpacingBefore(6);
                assetTable.setSpacingAfter(10);
                addTableHeader(assetTable, List.of("Ten tai san", "SL", "Tinh trang", "Gia den bu"), boldFont);
                for (Map<String, Object> asset : assets) {
                    addPlainCell(assetTable, str(asset.get("name")), bodyFont, Element.ALIGN_LEFT);
                    addPlainCell(assetTable, str(asset.get("quantity")), bodyFont, Element.ALIGN_CENTER);
                    addPlainCell(assetTable, str(asset.get("condition")), bodyFont, Element.ALIGN_CENTER);
                    addPlainCell(assetTable, formatVnd(asset.get("compensationValue")), bodyFont, Element.ALIGN_RIGHT);
                }
                doc.add(assetTable);
            }

            // Extra notes
            String notes = str(vars.get("termsNotes"));
            if (!notes.isBlank() && !notes.equals("-")) {
                doc.add(new Paragraph("4. DIEU KHOAN BO SUNG", sectionFont));
                Paragraph notesPara = new Paragraph(notes + "\n\n", bodyFont);
                notesPara.setSpacingBefore(4);
                doc.add(notesPara);
            }

            // Signatures block
            doc.add(new Paragraph("XAC NHAN KY DIEN TU CUA HAI BEN", sectionFont));
            PdfPTable sigTable = new PdfPTable(2);
            sigTable.setWidthPercentage(100);
            sigTable.setSpacingBefore(8);

            addSignatureCell(
                    sigTable,
                    "DAI DIEN BEN CHO THUE (BEN A)",
                    str(vars.get("landlordName")),
                    (byte[]) vars.get("landlordSignatureBytes"),
                    str(vars.get("landlordSignedAt")),
                    str(vars.get("landlordSignedIp")),
                    boldFont,
                    smallFont
            );
            addSignatureCell(
                    sigTable,
                    "DAI DIEN BEN THUE (BEN B)",
                    str(vars.get("tenantName")),
                    (byte[]) vars.get("tenantSignatureBytes"),
                    str(vars.get("tenantSignedAt")),
                    str(vars.get("tenantSignedIp")),
                    boldFont,
                    smallFont
            );
            doc.add(sigTable);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed to render contract PDF", ex);
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "Không thể tạo file PDF hợp đồng", ex);
        }
    }

    private byte[] renderTerminationPdf(Map<String, Object> vars) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            BaseFont baseFont = resolveBaseFont();
            Font titleFont = new Font(baseFont, 15, Font.BOLD, new Color(180, 83, 9));
            Font sectionFont = new Font(baseFont, 11, Font.BOLD, new Color(15, 23, 42));
            Font bodyFont = new Font(baseFont, 10, Font.NORMAL, Color.BLACK);
            Font boldFont = new Font(baseFont, 10, Font.BOLD, Color.BLACK);

            Paragraph title = new Paragraph("BIEN BAN THANH LY HOP DONG & QUYET TOAN TIEN COC\n", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);

            Paragraph sub = new Paragraph("Ma hop dong: " + str(vars.get("contractCode"))
                    + " | Ngay thanh ly: " + str(vars.get("terminatedAt")) + "\n\n", bodyFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            doc.add(sub);

            doc.add(new Paragraph("1. THONG TIN CHUNG", sectionFont));
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingBefore(6);
            infoTable.setSpacingAfter(10);
            addKeyValueRow(infoTable, "Khu tro / Phong", str(vars.get("buildingName")) + " - Phong " + str(vars.get("roomNumber")), boldFont, bodyFont);
            addKeyValueRow(infoTable, "Chu tro (Ben A)", str(vars.get("landlordName")), boldFont, bodyFont);
            addKeyValueRow(infoTable, "Khach thue (Ben B)", str(vars.get("tenantName")) + " (" + str(vars.get("tenantPhone")) + ")", boldFont, bodyFont);
            addKeyValueRow(infoTable, "Ly do thanh ly", str(vars.get("terminationReason")), boldFont, bodyFont);
            doc.add(infoTable);

            doc.add(new Paragraph("2. BANG QUYET TOAN HOAN COC", sectionFont));
            PdfPTable settleTable = new PdfPTable(2);
            settleTable.setWidthPercentage(100);
            settleTable.setSpacingBefore(6);
            settleTable.setSpacingAfter(12);
            addKeyValueRow(settleTable, "Tien coc ban dau (A)", formatVnd(vars.get("depositAmount")), boldFont, bodyFont);
            addKeyValueRow(settleTable, "Khau tru dien/nuoc le ngay (B)", "- " + formatVnd(vars.get("finalUtilityDeduction")), boldFont, bodyFont);
            addKeyValueRow(settleTable, "Khau tru hu hong/mat tai san (C)", "- " + formatVnd(vars.get("assetDamageDeduction")), boldFont, bodyFont);
            addKeyValueRow(settleTable, "SO TIEN HOAN TRA KHACH (A - B - C)", formatVnd(vars.get("depositRefundAmount")), boldFont, boldFont);
            doc.add(settleTable);

            @SuppressWarnings("unchecked")
            List<String> breakdownLines = (List<String>) vars.getOrDefault("breakdownLines", List.of());
            if (!breakdownLines.isEmpty()) {
                doc.add(new Paragraph("3. CHI TIET KHAU TRU", sectionFont));
                for (String line : breakdownLines) {
                    doc.add(new Paragraph(" - " + line, bodyFont));
                }
            }

            doc.add(new Paragraph("\nHai ben xac nhan da hoan tat doi chieu tai san, chot chi so dien nuoc va quyet toan tien coc.\n", bodyFont));

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed to render termination PDF", ex);
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "Không thể tạo biên bản thanh lý PDF", ex);
        }
    }

    private byte[] renderInvoicePdf(Map<String, Object> vars) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            BaseFont baseFont = resolveBaseFont();
            Font titleFont = new Font(baseFont, 15, Font.BOLD, new Color(6, 95, 70));
            Font sectionFont = new Font(baseFont, 11, Font.BOLD, new Color(15, 23, 42));
            Font bodyFont = new Font(baseFont, 9.5f, Font.NORMAL, Color.BLACK);
            Font boldFont = new Font(baseFont, 9.5f, Font.BOLD, Color.BLACK);
            Font smallFont = new Font(baseFont, 8.5f, Font.ITALIC, Color.DARK_GRAY);

            Paragraph title = new Paragraph("PHIEU THU TIEN PHONG & DICH VU\n", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);

            Paragraph sub = new Paragraph(
                    "Ma hoa don: " + str(vars.get("invoiceCode"))
                            + " | Ky thanh toan: " + str(vars.get("billingMonth"))
                            + " | Han dong: " + str(vars.get("dueDate")) + "\n\n",
                    bodyFont
            );
            sub.setAlignment(Element.ALIGN_CENTER);
            doc.add(sub);

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(10);
            addKeyValueRow(infoTable, "Khu tro / Phong", str(vars.get("buildingName")) + " - Phong " + str(vars.get("roomNumber")), boldFont, bodyFont);
            addKeyValueRow(infoTable, "Khach thue", str(vars.get("tenantName")) + " (" + str(vars.get("tenantPhone")) + ")", boldFont, bodyFont);
            addKeyValueRow(infoTable, "Ngay phat hanh", str(vars.get("issueDate")), boldFont, bodyFont);
            doc.add(infoTable);

            doc.add(new Paragraph("CHI TIET CAC KHOAN PHI", sectionFont));
            PdfPTable itemsTable = new PdfPTable(new float[]{4.2f, 1.3f, 2f, 2.2f});
            itemsTable.setWidthPercentage(100);
            itemsTable.setSpacingBefore(6);
            itemsTable.setSpacingAfter(10);
            addTableHeader(itemsTable, List.of("Hang muc", "So luong", "Don gia", "Thanh tien"), boldFont);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) vars.getOrDefault("items", List.of());
            for (Map<String, Object> item : items) {
                addPlainCell(itemsTable, str(item.get("description")), bodyFont, Element.ALIGN_LEFT);
                addPlainCell(itemsTable, str(item.get("quantity")) + " " + str(item.get("unitLabel")), bodyFont, Element.ALIGN_CENTER);
                addPlainCell(itemsTable, formatVnd(item.get("unitPriceSnapshot")), bodyFont, Element.ALIGN_RIGHT);
                addPlainCell(itemsTable, formatVnd(item.get("amount")), bodyFont, Element.ALIGN_RIGHT);
            }
            doc.add(itemsTable);

            PdfPTable totalsTable = new PdfPTable(2);
            totalsTable.setWidthPercentage(100);
            totalsTable.setSpacingAfter(12);
            addKeyValueRow(totalsTable, "Tam tinh", formatVnd(vars.get("subtotalAmount")), boldFont, bodyFont);
            addKeyValueRow(totalsTable, "Dieu chinh phat sinh", formatVnd(vars.get("adjustmentAmount")), boldFont, bodyFont);
            addKeyValueRow(totalsTable, "TONG CONG PHAI THANH TOAN", formatVnd(vars.get("totalAmount")), boldFont, titleFont);
            addKeyValueRow(totalsTable, "Da thanh toan", formatVnd(vars.get("paidAmount")), boldFont, bodyFont);
            doc.add(totalsTable);

            // VietQR Payment Box
            doc.add(new Paragraph("THONG TIN CHUYEN KHOAN VIETQR", sectionFont));
            PdfPTable qrTable = new PdfPTable(new float[]{3.2f, 1.8f});
            qrTable.setWidthPercentage(100);
            qrTable.setSpacingBefore(6);

            String bankInfo = "Ngan hang: " + str(vars.get("bankCode")) + "\n"
                    + "So tai khoan: " + str(vars.get("bankAccountNumber")) + "\n"
                    + "Chu tai khoan: " + str(vars.get("bankAccountName")) + "\n"
                    + "So tien: " + formatVnd(vars.get("remainingAmount")) + "\n"
                    + "Noi dung CK: " + str(vars.get("transferContent"));
            addInfoCell(qrTable, bankInfo, bodyFont);

            PdfPCell qrCell = new PdfPCell();
            qrCell.setPadding(8);
            qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            qrCell.setBorderColor(new Color(203, 213, 225));
            byte[] qrImageBytes = (byte[]) vars.get("vietQrImageBytes");
            if (qrImageBytes != null && qrImageBytes.length > 0) {
                try {
                    Image qrImg = Image.getInstance(qrImageBytes);
                    qrImg.scaleToFit(120, 120);
                    qrImg.setAlignment(Element.ALIGN_CENTER);
                    qrCell.addElement(qrImg);
                } catch (Exception ex) {
                    qrCell.addElement(new Paragraph("Quet ma VietQR tren ung dung RentFlow", smallFont));
                }
            } else {
                qrCell.addElement(new Paragraph("Quet ma VietQR tren cong Khach thue RentFlow", smallFont));
            }
            qrTable.addCell(qrCell);
            doc.add(qrTable);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed to render invoice PDF", ex);
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "Không thể tạo phiếu thu PDF", ex);
        }
    }

    private BaseFont resolveBaseFont() {
        for (String path : UNICODE_FONT_CANDIDATES) {
            File file = new File(path);
            if (file.exists() && file.canRead()) {
                try {
                    return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                } catch (Exception ignored) {
                    // Try next candidate
                }
            }
        }
        try {
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot initialize PDF font", ex);
        }
    }

    private void addInfoCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(8);
        cell.setBorderColor(new Color(203, 213, 225));
        table.addCell(cell);
    }

    private void addKeyValueRow(PdfPTable table, String key, String value, Font keyFont, Font valueFont) {
        PdfPCell kCell = new PdfPCell(new Phrase(key, keyFont));
        kCell.setPadding(6);
        kCell.setBackgroundColor(new Color(248, 250, 252));
        kCell.setBorderColor(new Color(226, 232, 240));
        table.addCell(kCell);

        PdfPCell vCell = new PdfPCell(new Phrase(value, valueFont));
        vCell.setPadding(6);
        vCell.setBorderColor(new Color(226, 232, 240));
        table.addCell(vCell);
    }

    private void addTableHeader(PdfPTable table, List<String> headers, Font font) {
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, font));
            cell.setPadding(6);
            cell.setBackgroundColor(new Color(241, 245, 249));
            cell.setBorderColor(new Color(203, 213, 225));
            table.addCell(cell);
        }
    }

    private void addPlainCell(PdfPTable table, String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        cell.setHorizontalAlignment(alignment);
        cell.setBorderColor(new Color(226, 232, 240));
        table.addCell(cell);
    }

    private void addSignatureCell(
            PdfPTable table,
            String roleTitle,
            String signerName,
            byte[] signatureBytes,
            String signedAt,
            String signedIp,
            Font boldFont,
            Font smallFont
    ) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(10);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBorderColor(new Color(203, 213, 225));

        Paragraph pTitle = new Paragraph(roleTitle, boldFont);
        pTitle.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pTitle);

        if (signatureBytes != null && signatureBytes.length > 0) {
            try {
                Image img = Image.getInstance(signatureBytes);
                img.scaleToFit(160, 70);
                img.setAlignment(Element.ALIGN_CENTER);
                cell.addElement(img);
            } catch (Exception ex) {
                log.warn("Could not embed signature image: {}", ex.getMessage());
            }
        } else {
            Paragraph empty = new Paragraph("\n\n(Chua ky)\n\n", smallFont);
            empty.setAlignment(Element.ALIGN_CENTER);
            cell.addElement(empty);
        }

        Paragraph pName = new Paragraph(signerName, boldFont);
        pName.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pName);

        Paragraph pAudit = new Paragraph("Thoi gian: " + signedAt + "\nIP: " + signedIp, smallFont);
        pAudit.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pAudit);

        table.addCell(cell);
    }

    private String formatVnd(Object value) {
        if (value == null) {
            return "0 VND";
        }
        BigDecimal number = value instanceof BigDecimal bd ? bd : new BigDecimal(value.toString());
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        symbols.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return df.format(number) + " VND";
    }

    private String str(Object value) {
        return value == null ? "-" : value.toString();
    }
}
