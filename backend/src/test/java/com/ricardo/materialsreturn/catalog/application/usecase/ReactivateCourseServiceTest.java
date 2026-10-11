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

class ReactivateCourseServiceTest {

    private final CourseRepository courses = mock(CourseRepository.class);
    private final ReactivateCourseService service =
            new ReactivateCourseService(courses);
    private final UUID id = UUID.randomUUID();

    private Course inactiveCourse() {
        return new Course(id, "Curso de teste", List.of("PR.0354"))
                .deactivate();
    }

    @Test
    void shouldReactivateInactiveCourse() {
        when(courses.findById(id)).thenReturn(Optional.of(inactiveCourse()));
        when(courses.reactivateIfInactive(id)).thenReturn(true);

        assertDoesNotThrow(() -> service.reactivate(id));

        verify(courses).reactivateIfInactive(id);
        verify(courses, never()).save(any(Course.class));
    }

    @Test
    void shouldRejectAlreadyActiveCourse() {
        when(courses.findById(id)).thenReturn(Optional.of(
                new Course(id, "Curso de teste", List.of("PR.0354"))
        ));

        assertThrows(IllegalStateException.class, () -> service.reactivate(id));

        verify(courses, never()).reactivateIfInactive(any());
        verify(courses, never()).save(any(Course.class));
    }

    @Test
    void shouldRejectMissingCourse() {
        when(courses.findById(id)).thenReturn(Optional.empty());

        assertThrows(CourseNotFoundException.class, () -> service.reactivate(id));

        verify(courses, never()).reactivateIfInactive(any());
        verify(courses, never()).save(any(Course.class));
    }

    @Test
    void shouldRejectMissingIdentifier() {
        assertThrows(IllegalArgumentException.class, () ->
                service.reactivate(null)
        );

        verifyNoInteractions(courses);
    }

    @Test
    void shouldRejectConcurrentStateChange() {
        when(courses.findById(id)).thenReturn(Optional.of(inactiveCourse()));
        when(courses.reactivateIfInactive(id)).thenReturn(false);

        assertThrows(IllegalStateException.class, () -> service.reactivate(id));

        verify(courses).reactivateIfInactive(id);
        verify(courses, never()).save(any(Course.class));
    }
}
