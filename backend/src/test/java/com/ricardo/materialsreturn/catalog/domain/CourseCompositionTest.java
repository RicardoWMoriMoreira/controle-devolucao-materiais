package com.ricardo.materialsreturn.catalog.domain;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseCompositionTest {

    @Test
    void shouldReplaceCompositionPreservingIdentityAndOriginal() {
        UUID id = UUID.randomUUID();
        Course original = new Course(
                id, "Brigada de incendio", List.of("PR.0354")
        );

        Course updated = original.withComposition(
                List.of("PR.0354", "SN.0201", "MA.0037")
        );

        assertEquals(id, updated.getId());
        assertEquals(original.getName(), updated.getName());
        assertEquals(
                List.of("PR.0354", "SN.0201", "MA.0037"),
                updated.getMaterialCodes()
        );
        assertEquals(List.of("PR.0354"), original.getMaterialCodes());
    }

    @Test
    void shouldRejectRepeatedMaterialsInNewComposition() {
        Course original = new Course(
                UUID.randomUUID(), "Brigada", List.of("PR.0354")
        );

        assertThrows(IllegalArgumentException.class, () ->
                original.withComposition(List.of("SN.0201", " SN.0201 "))
        );

        assertEquals(List.of("PR.0354"), original.getMaterialCodes());
    }
}
