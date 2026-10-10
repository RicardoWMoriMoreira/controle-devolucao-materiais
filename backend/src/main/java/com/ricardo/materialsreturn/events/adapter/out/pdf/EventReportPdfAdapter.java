package com.ricardo.materialsreturn.events.adapter.out.pdf;

import com.ricardo.materialsreturn.events.application.port.out.EventReportPdfGenerator;
import com.ricardo.materialsreturn.events.application.report.EventReportData;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Component;

@Component
public class EventReportPdfAdapter implements EventReportPdfGenerator {

    private static final float MARGIN = 40;
    private static final PDRectangle PAGE_SIZE = new PDRectangle(
            PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()
    );

    @Override
    public byte[] generate(List<EventReportData> events) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDFont regular = loadFont(document, "/fonts/report-regular.ttf");
            PDFont bold = loadFont(document, "/fonts/report-bold.ttf");

            document.getDocumentInformation().setTitle(
                    "Relatorio de devolucao de materiais"
            );

            if (events.isEmpty()) {
                drawEmptyPage(document, regular, bold);
            }

            for (EventReportData event : events) {
                if (event.materials().isEmpty()) {
                    throw new IllegalArgumentException(
                            "Evento sem materiais no relatorio."
                    );
                }

                for (int start = 0; start < event.materials().size(); start += 3) {
                    int end = Math.min(start + 3, event.materials().size());
                    drawEventPage(
                            document, regular, bold, event, start, end
                    );
                }
            }

            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "Nao foi possivel gerar o PDF.", exception
            );
        }
    }

    private void drawEventPage(
            PDDocument document,
            PDFont regular,
            PDFont bold,
            EventReportData event,
            int start,
            int end
    ) throws IOException {
        float width = PAGE_SIZE.getWidth() - 2 * MARGIN;
        var table = PdfMaterialTable.prepare(
                event.materials().subList(start, end),
                regular, bold, width
        );

        var eventLines = PdfTextLayout.wrap(
                "Evento: " + event.eventNumber(), bold, 12, width
        );
        var courseLines = PdfTextLayout.wrap(
                "Curso: " + event.courseName(), regular, 11, width
        );

        float tableTop = PAGE_SIZE.getHeight() - MARGIN - 42
                - eventLines.size() * 16
                - courseLines.size() * 16
                - 54;

        if (tableTop - table.height() < MARGIN + 30) {
            throw new IOException(
                    "Texto do evento ou material excede o espaco da pagina."
            );
        }

        PDPage page = new PDPage(PAGE_SIZE);
        document.addPage(page);

        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            float y = PAGE_SIZE.getHeight() - MARGIN;

            text(stream, bold, 17, MARGIN, y,
                    "Relat\u00f3rio de devolu\u00e7\u00e3o de materiais");

            y -= 42;
            y = lines(stream, bold, 12, MARGIN, y, eventLines);
            y = lines(stream, regular, 11, MARGIN, y, courseLines);
            y -= 6;

            String status = switch (event.returnStatus()) {
                case NAO_ENTREGUE -> "N\u00e3o entregue";
                case ENTREGUE -> "Entregue";
                case SEM_MATERIAIS_A_DEVOLVER -> "Sem materiais a devolver";
            };

            text(stream, bold, 11, MARGIN, y,
                    "Status da devolu\u00e7\u00e3o: " + status);

            text(stream, regular, 9, MARGIN, y - 20,
                    "Materiais " + (start + 1) + " a " + end
                            + " de " + event.materials().size());

            PdfMaterialTable.draw(
                    stream, table, regular, bold, MARGIN, tableTop
            );

            text(stream, regular, 9, MARGIN, MARGIN,
                    "P\u00e1gina " + document.getNumberOfPages());
        }
    }

    private void drawEmptyPage(
            PDDocument document, PDFont regular, PDFont bold
    ) throws IOException {
        PDPage page = new PDPage(PAGE_SIZE);
        document.addPage(page);

        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            text(stream, bold, 17, MARGIN, PAGE_SIZE.getHeight() - MARGIN,
                    "Relat\u00f3rio de devolu\u00e7\u00e3o de materiais");
            text(stream, regular, 12, MARGIN, PAGE_SIZE.getHeight() - MARGIN - 42,
                    "Nenhum evento encontrado para a consulta.");
        }
    }

    private PDFont loadFont(PDDocument document, String path) throws IOException {
        try (InputStream input = getClass().getResourceAsStream(path)) {
            if (input == null) {
                throw new IOException("Fonte nao encontrada: " + path);
            }

            return PDType0Font.load(document, input);
        }
    }

    private float lines(
            PDPageContentStream stream,
            PDFont font,
            float size,
            float x,
            float y,
            List<String> lines
    ) throws IOException {
        for (String line : lines) {
            text(stream, font, size, x, y, line);
            y -= 16;
        }
        return y;
    }

    private void text(
            PDPageContentStream stream,
            PDFont font,
            float size,
            float x,
            float y,
            String value
    ) throws IOException {
        stream.setNonStrokingColor(30 / 255f, 30 / 255f, 30 / 255f);
        stream.beginText();
        stream.setFont(font, size);
        stream.newLineAtOffset(x, y);
        stream.showText(value);
        stream.endText();
    }
}

