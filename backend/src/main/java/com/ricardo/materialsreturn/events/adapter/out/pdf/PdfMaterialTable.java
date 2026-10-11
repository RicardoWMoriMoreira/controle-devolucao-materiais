package com.ricardo.materialsreturn.events.adapter.out.pdf;

import com.ricardo.materialsreturn.events.application.report.EventReportData.MaterialReportData;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

final class PdfMaterialTable {

    private static final float FONT_SIZE = 9;
    private static final float LEADING = 11;
    private static final float PADDING = 3;

    private PdfMaterialTable() {
    }

    record Layout(
            List<List<List<String>>> rows,
            List<Float> heights,
            float columnWidth
    ) {
        float height() {
            return heights.stream().reduce(0f, Float::sum);
        }
    }

    static Layout prepare(
            List<MaterialReportData> materials,
            PDFont regular,
            PDFont bold,
            float width
    ) throws IOException {
        float columnWidth = width / (materials.size() + 1);
        List<List<String>> values = new ArrayList<>();

        List<String> headings = new ArrayList<>();
        headings.add("Quantidades");
        for (var material : materials) {
            headings.add(material.code() + " - " + ("MA.0037".equals(material.code()) ? "Kit estojo" : material.description()));
        }
        values.add(headings);

        values.add(quantityRow("Recebido", materials, 0));
        values.add(quantityRow("Entregue aos alunos", materials, 1));
        values.add(quantityRow("A devolver", materials, 2));

        List<List<List<String>>> rows = new ArrayList<>();
        List<Float> heights = new ArrayList<>();

        for (int row = 0; row < values.size(); row++) {
            PDFont font = row == 0 || row == 3 ? bold : regular;
            List<List<String>> cells = new ArrayList<>();
            int maxLines = 1;

            for (String value : values.get(row)) {
                var lines = PdfTextLayout.wrap(
                        value, font, FONT_SIZE, columnWidth - 2 * PADDING
                );
                cells.add(lines);
                maxLines = Math.max(maxLines, lines.size());
            }

            rows.add(cells);
            heights.add(maxLines * LEADING + 2 * PADDING);
        }

        return new Layout(rows, heights, columnWidth);
    }

    static void draw(
            PDPageContentStream stream,
            Layout layout,
            PDFont regular,
            PDFont bold,
            float x,
            float top
    ) throws IOException {
        float y = top;

        for (int row = 0; row < layout.rows().size(); row++) {
            float height = layout.heights().get(row);
            PDFont font = row == 0 || row == 3 ? bold : regular;

            for (int column = 0; column < layout.rows().get(row).size(); column++) {
                float cellX = x + column * layout.columnWidth();

                stream.setNonStrokingColor(
                        (row == 0 ? 235 : row == 3 ? 242 : 255) / 255f,
                        (row == 0 ? 240 : row == 3 ? 247 : 255) / 255f,
                        (row == 0 ? 248 : row == 3 ? 242 : 255) / 255f
                );
                stream.addRect(cellX, y - height, layout.columnWidth(), height);
                stream.fill();

                stream.setStrokingColor(190 / 255f, 190 / 255f, 190 / 255f);
                stream.setLineWidth(0.5f);
                stream.addRect(cellX, y - height, layout.columnWidth(), height);
                stream.stroke();

                stream.setNonStrokingColor(30 / 255f, 30 / 255f, 30 / 255f);
                stream.beginText();
                stream.setFont(font, FONT_SIZE);
                stream.setLeading(LEADING);
                stream.newLineAtOffset(cellX + PADDING, y - PADDING - FONT_SIZE);

                for (String line : layout.rows().get(row).get(column)) {
                    stream.showText(line);
                    stream.newLine();
                }
                stream.endText();
            }

            y -= height;
        }
    }

    private static List<String> quantityRow(
            String label, List<MaterialReportData> materials, int kind
    ) {
        List<String> row = new ArrayList<>();
        row.add(label);

        for (var material : materials) {
            int quantity = switch (kind) {
                case 0 -> material.receivedQuantity();
                case 1 -> material.distributedQuantity();
                default -> material.returnQuantity();
            };
            row.add(Integer.toString(quantity));
        }

        return row;
    }
}




