package com.ricardo.materialsreturn.events.adapter.out.pdf;

import com.ricardo.materialsreturn.events.application.port.out.EventReportPdfGenerator;
import com.ricardo.materialsreturn.events.application.report.EventReportData;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Component;

@Component
public class EventReportPdfAdapter implements EventReportPdfGenerator {

    private static final PDRectangle PAGE =
            new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
    private static final float MARGIN = 28;
    private static final float TOP = PAGE.getHeight() - MARGIN - 32;
    private static final float BOTTOM = MARGIN + 20;
    private static final float SIZE = 9;
    private static final float LEADING = 12;
    private static final float PAD = 5;
    private static final float WIDTH = PAGE.getWidth() - 2 * MARGIN;

    private static final float[] COLUMNS = {
            90, 145, WIDTH - 90 - 145 - 60 - 105 - 65 - 115,
            60, 105, 65, 115
    };

    private static final float[] INK = {0.10f, 0.16f, 0.24f};
    private static final float[] RED = {0.75f, 0.08f, 0.08f};
    private static final float[] GREEN = {0.05f, 0.45f, 0.20f};
    private static final float[] BLUE = {0.08f, 0.25f, 0.80f};

    private record Row(List<List<String>> cells, float height) {}

    private record Group(
            List<String> number,
            List<String> course,
            List<String> status,
            float[] statusColor,
            List<Row> rows,
            float minimumHeight
    ) {}

    private record Segment(Group group, List<Row> rows, float height) {}

    @Override
    public byte[] generate(List<EventReportData> events) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDFont regular = loadFont(document, "/fonts/report-regular.ttf");
            PDFont bold = loadFont(document, "/fonts/report-bold.ttf");

            document.getDocumentInformation().setTitle(
                    "Relatório de devolução de materiais"
            );

            Row header = row(List.of(
                    "Evento", "Curso", "Material", "Recebido",
                    "Entregue aos alunos", "A devolver", "Status"
            ), bold);

            float capacity = TOP - header.height() - BOTTOM;
            List<List<Segment>> pages = new ArrayList<>();
            List<Segment> current = new ArrayList<>();
            float remaining = capacity;

            for (EventReportData event : events) {
                Group group = prepare(event, regular, bold);
                float total = Math.max(
                        group.minimumHeight(),
                        group.rows().stream().map(Row::height).reduce(0f, Float::sum)
                );

                // Mantém o evento inteiro quando ele cabe em uma página.
                if (total <= capacity && total > remaining && !current.isEmpty()) {
                    pages.add(List.copyOf(current));
                    current.clear();
                    remaining = capacity;
                }

                int start = 0;
                while (start < group.rows().size()) {
                    int end = start;
                    float rowHeight = 0;

                    while (end < group.rows().size()) {
                        float candidate = rowHeight + group.rows().get(end).height();
                        if (Math.max(candidate, group.minimumHeight()) > remaining) {
                            break;
                        }
                        rowHeight = candidate;
                        end++;
                    }

                    if (end == start) {
                        if (current.isEmpty()) {
                            throw new IOException(
                                    "Texto muito longo para uma página do relatório."
                            );
                        }
                        pages.add(List.copyOf(current));
                        current.clear();
                        remaining = capacity;
                        continue;
                    }

                    float height = Math.max(rowHeight, group.minimumHeight());
                    current.add(new Segment(
                            group, List.copyOf(group.rows().subList(start, end)), height
                    ));
                    remaining -= height;
                    start = end;

                    if (start < group.rows().size()) {
                        pages.add(List.copyOf(current));
                        current.clear();
                        remaining = capacity;
                    }
                }
            }

            if (!current.isEmpty()) {
                pages.add(List.copyOf(current));
            }
            if (pages.isEmpty()) {
                pages.add(List.of());
            }

            for (int index = 0; index < pages.size(); index++) {
                drawPage(document, pages.get(index), header, regular, bold,
                        index + 1, pages.size());
            }

            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException("Não foi possível gerar o PDF.", exception);
        }
    }

    private Group prepare(EventReportData event, PDFont regular, PDFont bold)
            throws IOException {
        if (event.materials().isEmpty()) {
            throw new IllegalArgumentException("Evento sem materiais no relatório.");
        }

        String status = switch (event.returnStatus()) {
            case NAO_ENTREGUE -> "Não entregue";
            case ENTREGUE -> "Entregue";
            case SEM_MATERIAIS_A_DEVOLVER -> "Sem materiais a devolver";
        };
        float[] color = switch (event.returnStatus()) {
            case NAO_ENTREGUE -> RED;
            case ENTREGUE -> GREEN;
            case SEM_MATERIAIS_A_DEVOLVER -> BLUE;
        };

        List<String> number = wrap(event.eventNumber(), bold, 0);
        List<String> course = wrap(event.courseName(), regular, 1);
        List<String> statusLines = wrap(status, bold, 6);

        int lines = Math.max(number.size(), Math.max(course.size(), statusLines.size()));
        float minimum = lines * LEADING + 2 * PAD;

        List<Row> rows = new ArrayList<>();
        for (var material : event.materials()) {
            rows.add(row(List.of(
                    "", "", material.description(),
                    Integer.toString(material.receivedQuantity()),
                    Integer.toString(material.distributedQuantity()),
                    Integer.toString(material.returnQuantity()), ""
            ), regular));
        }

        return new Group(number, course, statusLines, color, List.copyOf(rows), minimum);
    }

    private Row row(List<String> values, PDFont font) throws IOException {
        List<List<String>> cells = new ArrayList<>();
        int count = 1;
        for (int column = 0; column < values.size(); column++) {
            List<String> lines = wrap(values.get(column), font, column);
            cells.add(lines);
            count = Math.max(count, lines.size());
        }
        return new Row(List.copyOf(cells), count * LEADING + 2 * PAD);
    }

    private List<String> wrap(String value, PDFont font, int column)
            throws IOException {
        return PdfTextLayout.wrap(value, font, SIZE, COLUMNS[column] - 2 * PAD);
    }

    private void drawPage(
            PDDocument document, List<Segment> segments, Row header,
            PDFont regular, PDFont bold, int pageNumber, int pageCount
    ) throws IOException {
        PDPage page = new PDPage(PAGE);
        document.addPage(page);

        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            text(stream, bold, 15, MARGIN, PAGE.getHeight() - MARGIN,
                    "Relatório de devolução de materiais", INK);

            stream.setNonStrokingColor(0.94f, 0.96f, 0.98f);
            stream.addRect(MARGIN, TOP - header.height(), WIDTH, header.height());
            stream.fill();

            for (int col = 0; col < COLUMNS.length; col++) {
                cell(stream, bold, header.cells().get(col), col, TOP,
                        header.height(), INK, col >= 3 && col <= 5);
            }

            float top = TOP - header.height();
            line(stream, MARGIN, MARGIN + WIDTH, top);

            if (segments.isEmpty()) {
                text(stream, regular, 10, MARGIN, top - 22,
                        "Nenhum evento encontrado para a consulta.", INK);
            }

            for (Segment segment : segments) {
                Group group = segment.group();
                cell(stream, bold, group.number(), 0, top, segment.height(), INK, false);
                cell(stream, regular, group.course(), 1, top, segment.height(), INK, false);
                cell(stream, bold, group.status(), 6, top, segment.height(),
                        group.statusColor(), false);

                float rowTop = top;
                for (int index = 0; index < segment.rows().size(); index++) {
                    Row row = segment.rows().get(index);
                    float height = row.height();

                    if (index == segment.rows().size() - 1) {
                        height = rowTop - (top - segment.height());
                    }

                    for (int col = 2; col <= 5; col++) {
                        cell(stream, col == 5 ? bold : regular, row.cells().get(col),
                                col, rowTop, height, col == 5 ? BLUE : INK, col >= 3);
                    }

                    rowTop -= height;
                    if (index < segment.rows().size() - 1) {
                        line(stream, columnX(2), columnX(6), rowTop);
                    }
                }

                top -= segment.height();
                line(stream, MARGIN, MARGIN + WIDTH, top);
            }

            text(stream, regular, 9, MARGIN, MARGIN,
                    "Página " + pageNumber + " de " + pageCount, INK);
        }
    }

    private void cell(
            PDPageContentStream stream, PDFont font, List<String> lines,
            int column, float top, float height, float[] color, boolean centered
    ) throws IOException {
        float y = top - (height - lines.size() * LEADING) / 2 - SIZE;
        for (String value : lines) {
            float x = columnX(column) + PAD;
            if (centered) {
                float textWidth = font.getStringWidth(value) * SIZE / 1000;
                x = columnX(column) + (COLUMNS[column] - textWidth) / 2;
            }
            text(stream, font, SIZE, x, y, value, color);
            y -= LEADING;
        }
    }

    private float columnX(int column) {
        float x = MARGIN;
        for (int index = 0; index < column; index++) {
            x += COLUMNS[index];
        }
        return x;
    }

    private void line(PDPageContentStream stream, float start, float end, float y)
            throws IOException {
        stream.setStrokingColor(0.78f, 0.83f, 0.89f);
        stream.setLineWidth(0.5f);
        stream.moveTo(start, y);
        stream.lineTo(end, y);
        stream.stroke();
    }

    private void text(
            PDPageContentStream stream, PDFont font, float size,
            float x, float y, String value, float[] color
    ) throws IOException {
        stream.setNonStrokingColor(color[0], color[1], color[2]);
        stream.beginText();
        stream.setFont(font, size);
        stream.newLineAtOffset(x, y);
        stream.showText(value);
        stream.endText();
    }

    private PDFont loadFont(PDDocument document, String path) throws IOException {
        try (InputStream input = getClass().getResourceAsStream(path)) {
            if (input == null) {
                throw new IOException("Fonte não encontrada: " + path);
            }
            return PDType0Font.load(document, input);
        }
    }
}