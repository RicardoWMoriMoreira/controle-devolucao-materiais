package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegisterCourseServiceTest {

    private final CourseRepository courses = mock(CourseRepository.class);
    private final MaterialRepository materials = mock(MaterialRepository.class);
    private final RegisterCourseService service =
            new RegisterCourseService(courses, materials);

    private Material material(String code) {
        return new Material(code, "Apostila", MaterialType.APOSTILA);
    }

    @Test
    void shouldSaveCourseWithActiveMaterials() {
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(material("PR.0354")));
        when(materials.findByCode("SN.0201"))
                .thenReturn(Optional.of(material("SN.0201")));

        Course course = service.register(
                "Brigada", List.of(" PR.0354 ", "SN.0201")
        );

        assertNotNull(course.getId());
        assertEquals(List.of("PR.0354", "SN.0201"), course.getMaterialCodes());
        verify(courses).save(course);
    }

    @Test
    void shouldRejectMissingMaterialWithoutSaving() {
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(material("PR.0354")));
        when(materials.findByCode("SN.0201")).thenReturn(Optional.empty());

        var exception = assertThrows(IllegalArgumentException.class, () ->
                service.register("Brigada", List.of("PR.0354", "SN.0201"))
        );

        assertEquals("Material nao cadastrado: SN.0201", exception.getMessage());
        verify(courses, never()).save(any());
    }

    @Test
    void shouldRejectInactiveMaterialWithoutSaving() {
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(material("PR.0354").deactivate()));

        var exception = assertThrows(IllegalArgumentException.class, () ->
                service.register("Brigada", List.of("PR.0354"))
        );

        assertEquals("Material inativo: PR.0354", exception.getMessage());
        verify(courses, never()).save(any());
    }

    @Test
    void shouldRejectInvalidCourseBeforeAccessingRepositories() {
        assertThrows(IllegalArgumentException.class, () ->
                service.register(" ", List.of("PR.0354"))
        );

        verifyNoInteractions(courses, materials);
    }
}
