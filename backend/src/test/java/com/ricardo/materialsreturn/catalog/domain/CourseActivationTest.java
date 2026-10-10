package com.ricardo.materialsreturn.catalog.domain;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseActivationTest {

    @Test
    void shouldCreateActiveCourse() {
        var course = new Course(UUID.randomUUID(), "Brigada", List.of("PR.0354"));

        assertTrue(course.isActive());
    }

    @Test
    void shouldDeactivatePreservingDataAndOriginal() {
        var original = new Course(
                UUID.randomUUID(), "Brigada", List.of("PR.0354")
        );

        var inactive = original.deactivate();

        assertTrue(original.isActive());
        assertFalse(inactive.isActive());
        assertEquals(original.getId(), inactive.getId());
        assertEquals(original.getName(), inactive.getName());
        assertEquals(original.getMaterialCodes(), inactive.getMaterialCodes());
    }

    @Test
    void shouldRestoreInactiveCourse() {
        var course = Course.restore(
                UUID.randomUUID(), "Brigada", List.of("PR.0354"), false
        );

        assertFalse(course.isActive());
    }

    @Test
    void shouldPreserveInactiveStateWhenChangingComposition() {
        var inactive = new Course(
                UUID.randomUUID(), "Brigada", List.of("PR.0354")
        ).deactivate();

        var updated = inactive.withComposition(List.of("SN.0201"));

        assertFalse(updated.isActive());
        assertEquals(List.of("PR.0354"), inactive.getMaterialCodes());
        assertEquals(List.of("SN.0201"), updated.getMaterialCodes());
    }
}
