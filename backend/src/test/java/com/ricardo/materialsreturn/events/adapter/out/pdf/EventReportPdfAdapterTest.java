package com.ricardo.materialsreturn.events.adapter.out.pdf;

import com.ricardo.materialsreturn.events.application.report.EventReportData;
import com.ricardo.materialsreturn.events.application.report.EventReportData.MaterialReportData;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventReportPdfAdapterTest {

    private final EventReportPdfAdapter generator = new EventReportPdfAdapter();

    private MaterialReportData material(String code, String description) {
        return new MaterialReportData(code, description, 20, 11, 9);
    }

    @Test
    void shouldGenerateReadablePdfWithEventAndMaterials() throws Exception {
        var event = new EventReportData(
                "267777",
                "Brigada de inc\u00eandio",
                ReturnStatus.NAO_ENTREGUE,
                List.of(
                        material("PR.0354", "Combate a inc\u00eandio"),
                        material("SN.0201", "Primeiros socorros"),
                        material("MA.0037", "Estojo completo")
                )
        );

        try (var document = Loader.loadPDF(generator.generate(List.of(event)))) {
            assertEquals(1, document.getNumberOfPages());
            assertTrue(document.getPage(0).getMediaBox().getWidth()
                    > document.getPage(0).getMediaBox().getHeight());

            String text = new PDFTextStripper().getText(document);

            assertTrue(text.contains("267777"));
            assertTrue(text.contains("Brigada de inc\u00eandio"));
            assertTrue(text.contains("N\u00e3o entregue"));
            assertTrue(text.contains("PR.0354"));
            assertTrue(text.contains("SN.0201"));
            assertTrue(text.contains("MA.0037"));
            assertTrue(text.contains("A devolver"));
            assertTrue(text.contains("20"));
            assertTrue(text.contains("11"));
            assertTrue(text.contains("9"));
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
    void shouldSplitFourMaterialsAcrossTwoPages() throws Exception {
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
            assertEquals(2, document.getNumberOfPages());

            var stripper = new PDFTextStripper();
            stripper.setStartPage(2);
            stripper.setEndPage(2);

            String text = stripper.getText(document);
            assertTrue(text.contains("Material D"));
            assertTrue(text.contains("Entregue"));
        }
    }
}
