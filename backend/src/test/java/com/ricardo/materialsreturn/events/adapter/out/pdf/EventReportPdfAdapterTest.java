package com.ricardo.materialsreturn.events.adapter.out.pdf;

import com.ricardo.materialsreturn.events.application.report.EventReportData;
import com.ricardo.materialsreturn.events.application.report.EventReportData.MaterialReportData;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import java.util.stream.IntStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventReportPdfAdapterTest {

    private final EventReportPdfAdapter generator = new EventReportPdfAdapter();

    private MaterialReportData material(String code, String description) {
        return new MaterialReportData(code, description, 20, 11, 9);
    }

    @Test
    void shouldGenerateReadableLandscapeA4Report() throws Exception {
        var event = new EventReportData(
                "267777",
                "Brigada de incêndio",
                ReturnStatus.NAO_ENTREGUE,
                List.of(
                        material("PR.0354", "Combate a incêndio"),
                        material("SN.0201", "Primeiros socorros"),
                        material("MA.0037", "Estojo completo")
                )
        );

        try (var document = Loader.loadPDF(generator.generate(List.of(event)))) {
            assertEquals(1, document.getNumberOfPages());

            var size = document.getPage(0).getMediaBox();
            assertEquals(PDRectangle.A4.getHeight(), size.getWidth(), 0.1f);
            assertEquals(PDRectangle.A4.getWidth(), size.getHeight(), 0.1f);

            String text = new PDFTextStripper().getText(document);

            for (String expected : List.of(
                    "267777", "Brigada de incêndio", "Não entregue",
                    "Combate a incêndio", "Primeiros socorros", "Estojo completo",
                    "Recebido", "Entregue aos alunos", "A devolver", "Status"
            )) {
                assertTrue(text.contains(expected), "Texto ausente: " + expected);
            }

            assertTrue(text.matches("(?s).*\\b20\\b.*"));
            assertTrue(text.matches("(?s).*\\b11\\b.*"));
            assertTrue(text.matches("(?s).*\\b9\\b.*"));
        }
    }

    @Test
    void shouldGenerateEmptyReportMessage() throws Exception {
        try (var document = Loader.loadPDF(generator.generate(List.of()))) {
            assertEquals(1, document.getNumberOfPages());

            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Nenhum evento encontrado"));
        }
    }

    @Test
    void shouldKeepFourMaterialsOnOnePage() throws Exception {
        var event = new EventReportData(
                "267778", "Curso", ReturnStatus.ENTREGUE,
                List.of(
                        material("A", "Material A"),
                        material("B", "Material B"),
                        material("C", "Material C"),
                        material("D", "Material D")
                )
        );

        try (var document = Loader.loadPDF(generator.generate(List.of(event)))) {
            assertEquals(1, document.getNumberOfPages());

            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("267778"));
            assertTrue(text.contains("Entregue"));

            for (String name : List.of("Material A", "Material B", "Material C", "Material D")) {
                assertTrue(text.contains(name), "Material ausente: " + name);
            }
        }
    }

    @Test
    void shouldKeepSixCompactEventsOnOnePage() throws Exception {
        var events = IntStream.rangeClosed(1, 6)
                .mapToObj(index -> new EventReportData(
                        "EVENT-" + index,
                        "Curso",
                        ReturnStatus.NAO_ENTREGUE,
                        List.of(material("PR.0354", "Apostila"))
                ))
                .toList();

        try (var document = Loader.loadPDF(generator.generate(events))) {
            assertEquals(1, document.getNumberOfPages());

            String text = new PDFTextStripper().getText(document);
            for (int index = 1; index <= 6; index++) {
                assertTrue(text.contains("EVENT-" + index));
            }
        }
    }

    @Test
    void shouldPaginateLargeEventWithoutLosingOrDuplicatingMaterials() throws Exception {
        var materials = IntStream.rangeClosed(1, 60)
                .mapToObj(index -> material(
                        "M-" + index,
                        String.format("ITEM-%03d-FIM", index)
                ))
                .toList();

        var event = new EventReportData(
                "EVENTO-LONGO", "Curso de teste", ReturnStatus.NAO_ENTREGUE, materials
        );

        try (var document = Loader.loadPDF(generator.generate(List.of(event)))) {
            assertTrue(document.getNumberOfPages() > 1);

            String fullText = new PDFTextStripper().getText(document);

            for (var item : materials) {
                String name = item.description();
                int first = fullText.indexOf(name);
                assertTrue(first >= 0, "Material ausente: " + name);
                assertEquals(-1, fullText.indexOf(name, first + name.length()),
                        "Material duplicado: " + name);
            }

            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                var stripper = new PDFTextStripper();
                stripper.setStartPage(page);
                stripper.setEndPage(page);

                String text = stripper.getText(document);
                assertTrue(text.contains("EVENTO-LONGO"), "Identificação ausente. Texto extraído: " + text);
                assertTrue(text.contains("Curso de teste"), "Curso ausente. Texto extraído: " + text);
                assertTrue(text.contains("Não entregue"), "Status ausente. Texto extraído: " + text);
                assertTrue(text.contains("Recebido"), "Cabeçalho ausente. Texto extraído: " + text);
                assertTrue(text.contains("A devolver"), "Cabeçalho ausente. Texto extraído: " + text);
                assertTrue(text.contains(
                        "Página " + page + " de " + document.getNumberOfPages()
                ));
            }
        }
    }

    @Test
    void shouldDisplayNoMaterialsToReturnStatus() throws Exception {
        var event = new EventReportData(
                "EVENTO-ZERO",
                "Curso",
                ReturnStatus.SEM_MATERIAIS_A_DEVOLVER,
                List.of(new MaterialReportData("A", "Apostila", 20, 20, 0))
        );

        try (var document = Loader.loadPDF(generator.generate(List.of(event)))) {
            String text = new PDFTextStripper().getText(document)
                    .replaceAll("\\s+", " ");

            assertTrue(text.contains("Sem materiais a devolver"), "Status ausente. Texto extraído: " + text);
            assertTrue(text.contains("EVENTO-ZERO"));
            assertTrue(text.matches("(?s).*\\b0\\b.*"));
        }
    }
}