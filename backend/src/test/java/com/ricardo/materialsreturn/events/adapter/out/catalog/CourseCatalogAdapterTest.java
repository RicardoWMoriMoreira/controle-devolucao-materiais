package com.ricardo.materialsreturn.events.adapter.out.catalog;

import com.ricardo.materialsreturn.catalog.application.port.in.FindCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.FindMaterialsUseCase;
import com.ricardo.materialsreturn.catalog.domain.Course;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseCatalogAdapterTest {

    private final FindCourseUseCase courses = mock(FindCourseUseCase.class);
    private final FindMaterialsUseCase materials = mock(FindMaterialsUseCase.class);
    private final CourseCatalogAdapter adapter =
            new CourseCatalogAdapter(courses, materials);
    private final UUID id = UUID.randomUUID();

    @Test
    void shouldIdentifyInactiveAndMissingMaterials() {
        when(courses.findById(id)).thenReturn(Optional.of(
                new Course(id, "Brigada", List.of("A", "B", "C"))
        ));
        when(materials.findByCodes(Set.of("A", "B", "C")))
                .thenReturn(List.of(
                        new Material("A", "Apostila A", MaterialType.APOSTILA),
                        new Material("B", "Apostila B", MaterialType.APOSTILA)
                                .deactivate()
                ));

        var composition = adapter.findById(id).orElseThrow();

        assertEquals(List.of("A", "B", "C"), composition.materialCodes());
        assertEquals(List.of("B", "C"), composition.unavailableMaterialCodes());
    }

    @Test
    void shouldAcceptActiveMaterialsWithNoUnavailableCodes() {
        when(courses.findById(id)).thenReturn(Optional.of(
                new Course(id, "Curso", List.of("A"))
        ));
        when(materials.findByCodes(Set.of("A"))).thenReturn(List.of(
                new Material("A", "Apostila", MaterialType.APOSTILA)
        ));

        assertTrue(adapter.findById(id).orElseThrow()
                .unavailableMaterialCodes().isEmpty());
    }

    @Test
    void shouldReturnEmptyWhenCourseDoesNotExist() {
        when(courses.findById(id)).thenReturn(Optional.empty());

        assertTrue(adapter.findById(id).isEmpty());
        verifyNoInteractions(materials);
    }

    @Test
    void shouldExposeInactiveCourseState() {
        when(courses.findById(id)).thenReturn(Optional.of(
                new Course(id, "Curso", List.of("A")).deactivate()
        ));
        when(materials.findByCodes(Set.of("A"))).thenReturn(List.of(
                new Material("A", "Apostila", MaterialType.APOSTILA)
        ));

        var composition = adapter.findById(id).orElseThrow();

        assertFalse(composition.active());
        assertEquals(List.of("A"), composition.materialCodes());
        assertTrue(composition.unavailableMaterialCodes().isEmpty());
    }
}
