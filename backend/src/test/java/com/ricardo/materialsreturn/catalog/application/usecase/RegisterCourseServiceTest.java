package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegisterCourseServiceTest {

    private final CourseRepository courses = mock(CourseRepository.class);
    private final MaterialRepository materials = mock(MaterialRepository.class);
    private final RegisterCourseService service =
            new RegisterCourseService(courses, materials);

    @Test
    void shouldSaveCourseWithExistingMaterials() {
        when(materials.existsByCode("PR.0354")).thenReturn(true);
        when(materials.existsByCode("SN.0201")).thenReturn(true);

        Course course = service.register(
                "Brigada", List.of(" PR.0354 ", "SN.0201")
        );

        assertNotNull(course.getId());
        assertEquals(List.of("PR.0354", "SN.0201"), course.getMaterialCodes());
        verify(materials).existsByCode("PR.0354");
        verify(materials).existsByCode("SN.0201");
        verify(courses).save(course);
    }

    @Test
    void shouldRejectMissingMaterialWithoutSaving() {
        when(materials.existsByCode("PR.0354")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () ->
                service.register("Brigada", List.of("PR.0354", "SN.0201"))
        );

        verify(courses, never()).save(any(Course.class));
    }

    @Test
    void shouldRejectInvalidCourseBeforeAccessingRepositories() {
        assertThrows(IllegalArgumentException.class, () ->
                service.register(" ", List.of("PR.0354"))
        );

        verifyNoInteractions(courses, materials);
    }
}
