package com.eventqr.participation;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import java.io.ByteArrayOutputStream;
import java.util.List;

/** A plain landscape PDF: a title, summary lines and one table. */
public final class PdfWriter {
    private PdfWriter() {
    }

    public static byte[] report(String title, List<String> summary, List<String> header, List<List<String>> rows) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
        com.lowagie.text.pdf.PdfWriter.getInstance(doc, out);
        doc.open();
        doc.add(new Paragraph(title, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16)));
        Font small = FontFactory.getFont(FontFactory.HELVETICA, 9);
        for (String line : summary) {
            doc.add(new Paragraph(line, small));
        }
        doc.add(new Paragraph(" "));
        if (!header.isEmpty()) {
            PdfPTable table = new PdfPTable(header.size());
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7);
            Font cell = FontFactory.getFont(FontFactory.HELVETICA, 7);
            for (String h : header) {
                PdfPCell c = new PdfPCell(new Phrase(h, bold));
                c.setHorizontalAlignment(Element.ALIGN_LEFT);
                table.addCell(c);
            }
            for (List<String> row : rows) {
                for (String v : row) {
                    table.addCell(new PdfPCell(new Phrase(v == null ? "" : v, cell)));
                }
            }
            doc.add(table);
        }
        doc.close();
        return out.toByteArray();
    }
}
