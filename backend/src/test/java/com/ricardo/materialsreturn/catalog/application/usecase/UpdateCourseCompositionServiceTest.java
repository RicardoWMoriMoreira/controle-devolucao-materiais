package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.CourseNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.out.*;
import com.ricardo.materialsreturn.catalog.domain.Course;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UpdateCourseCompositionServiceTest {

    private final CourseRepository courses = mock(CourseRepository.class);
    private final MaterialRepository materials = mock(MaterialRepository.class);
    private final UpdateCourseCompositionService service =
            new UpdateCourseCompositionService(courses, materials);
    private final UUID id = UUID.randomUUID();

    private Course originalCourse() {
        return new Course(id, "Brigada", List.of("PR.0354"));
    }

    private Material material(String code) {
        return new Material(code, "Apostila", MaterialType.APOSTILA);
    }

    @Test
    void shouldUpdateCompositionPreservingOriginal() {
        Course original = originalCourse();
        when(courses.findById(id)).thenReturn(Optional.of(original));
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(material("PR.0354")));
        when(materials.findByCode("SN.0201"))
                .thenReturn(Optional.of(material("SN.0201")));
        when(courses.updateCompositionIfUnchanged(
                same(original), any(Course.class)
        )).thenReturn(true);

        Course updated = service.update(id, List.of("PR.0354", " SN.0201 "));

        assertEquals(List.of("PR.0354"), original.getMaterialCodes());
        assertEquals(List.of("PR.0354", "SN.0201"), updated.getMaterialCodes());
        assertEquals(id, updated.getId());
        verify(courses).updateCompositionIfUnchanged(original, updated);
    }

    @Test
    void shouldRejectMissingCourse() {
        when(courses.findById(id)).thenReturn(Optional.empty());

        assertThrows(CourseNotFoundException.class, () ->
                service.update(id, List.of("PR.0354"))
        );

        verifyNoInteractions(materials);
        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
    }

    @Test
    void shouldRejectMissingMaterial() {
        when(courses.findById(id)).thenReturn(Optional.of(originalCourse()));
        when(materials.findByCode("INEXISTENTE")).thenReturn(Optional.empty());

        var exception = assertThrows(IllegalArgumentException.class, () ->
                service.update(id, List.of("INEXISTENTE"))
        );

        assertEquals("Material nao cadastrado: INEXISTENTE", exception.getMessage());
        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
    }

    @Test
    void shouldRejectInactiveMaterial() {
        when(courses.findById(id)).thenReturn(Optional.of(originalCourse()));
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(material("PR.0354").deactivate()));

        var exception = assertThrows(IllegalArgumentException.class, () ->
                service.update(id, List.of("PR.0354"))
        );

        assertEquals("Material inativo: PR.0354", exception.getMessage());
        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
    }

    @Test
    void shouldRejectRepeatedMaterials() {
        when(courses.findById(id)).thenReturn(Optional.of(originalCourse()));

        assertThrows(IllegalArgumentException.class, () ->
                service.update(id, List.of("PR.0354", " PR.0354 "))
        );

        verifyNoInteractions(materials);
        verify(courses, never()).updateCompositionIfUnchanged(any(), any());
    }

    @Test
    void shouldRejectConcurrentChange() {
        when(courses.findById(id)).thenReturn(Optional.of(originalCourse()));
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(material("PR.0354")));
        when(courses.updateCompositionIfUnchanged(any(), any())).thenReturn(false);

        assertThrows(IllegalStateException.class, () ->
                service.update(id, List.of("PR.0354"))
        );
    }
}
