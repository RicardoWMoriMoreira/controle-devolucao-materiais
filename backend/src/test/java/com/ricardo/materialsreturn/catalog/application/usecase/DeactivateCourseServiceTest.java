package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.CourseNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeactivateCourseServiceTest {

    private final CourseRepository courses = mock(CourseRepository.class);
    private final DeactivateCourseService service =
            new DeactivateCourseService(courses);
    private final UUID id = UUID.randomUUID();

    private Course activeCourse() {
        return new Course(id, "Brigada", List.of("PR.0354"));
    }

    @Test
    void shouldDeactivatePreservingCourseData() {
        when(courses.findById(id)).thenReturn(Optional.of(activeCourse()));
        when(courses.deactivateIfActive(id)).thenReturn(true);

        var result = service.deactivate(id);

        assertFalse(result.isActive());
        assertEquals(id, result.getId());
        assertEquals("Brigada", result.getName());
        assertEquals(List.of("PR.0354"), result.getMaterialCodes());
        verify(courses).deactivateIfActive(id);
    }

    @Test
    void shouldRejectMissingCourse() {
        when(courses.findById(id)).thenReturn(Optional.empty());

        assertThrows(CourseNotFoundException.class,
                () -> service.deactivate(id));

        verify(courses, never()).deactivateIfActive(any());
    }

    @Test
    void shouldRejectAlreadyInactiveCourse() {
        when(courses.findById(id))
                .thenReturn(Optional.of(activeCourse().deactivate()));

        assertThrows(IllegalStateException.class,
                () -> service.deactivate(id));

        verify(courses, never()).deactivateIfActive(any());
    }

    @Test
    void shouldRejectWhenConditionalUpdateFails() {
        when(courses.findById(id)).thenReturn(Optional.of(activeCourse()));
        when(courses.deactivateIfActive(id)).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> service.deactivate(id));
    }

    @Test
    void shouldRejectMissingIdBeforeAccessingRepository() {
        assertThrows(IllegalArgumentException.class,
                () -> service.deactivate(null));

        verifyNoInteractions(courses);
    }
}
