package com.ricardo.materialsreturn.catalog.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseTest {

    @Test
    void shouldCreateCourseWithNormalizedData() {
        UUID id = UUID.randomUUID();

        Course course = new Course(
                id, " Brigada de incendio ", List.of(" PR.0354 ", "SN.0201")
        );

        assertEquals(id, course.getId());
        assertEquals("Brigada de incendio", course.getName());
        assertEquals(List.of("PR.0354", "SN.0201"), course.getMaterialCodes());
    }

    @Test
    void shouldRejectMissingName() {
        for (String name : new String[]{null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () ->
                    new Course(UUID.randomUUID(), name, List.of())
            );
        }
    }

    @Test
    void shouldRejectDuplicateMaterialsAfterNormalization() {
        assertThrows(IllegalArgumentException.class, () ->
                new Course(
                        UUID.randomUUID(), "Brigada",
                        List.of("PR.0354", " PR.0354 ")
                )
        );
    }

    @Test
    void shouldProtectCompositionFromExternalChanges() {
        List<String> codes = new ArrayList<>(List.of("PR.0354"));
        Course course = new Course(UUID.randomUUID(), "Brigada", codes);

        codes.clear();

        assertEquals(List.of("PR.0354"), course.getMaterialCodes());
        assertThrows(UnsupportedOperationException.class, () ->
                course.getMaterialCodes().add("SN.0201")
        );
    }

    @Test
    void shouldRejectMissingId() {
        assertThrows(IllegalArgumentException.class, () ->
                new Course(null, "Brigada", List.of())
        );
    }

    @Test
    void shouldRejectMissingComposition() {
        assertThrows(IllegalArgumentException.class, () ->
                new Course(UUID.randomUUID(), "Brigada", null)
        );
    }
}
