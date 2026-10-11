package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ListCoursesServiceTest {

    @Test
    void shouldListAllWhenFilterIsAbsent() {
        var repository = mock(CourseRepository.class);
        var expected = List.of(
                new Course(UUID.randomUUID(), "Curso", List.of("A"))
        );
        when(repository.findAll()).thenReturn(expected);

        assertEquals(expected, new ListCoursesService(repository).list());

        verify(repository).findAll();
        verify(repository, never()).findByActive(anyBoolean());
    }

    @Test
    void shouldQueryActiveCourses() {
        var repository = mock(CourseRepository.class);
        var expected = List.of(
                new Course(UUID.randomUUID(), "Curso", List.of("A"))
        );
        when(repository.findByActive(true)).thenReturn(expected);

        assertEquals(expected, new ListCoursesService(repository).list(true));

        verify(repository).findByActive(true);
        verify(repository, never()).findAll();
    }

    @Test
    void shouldQueryInactiveCourses() {
        var repository = mock(CourseRepository.class);
        var expected = List.of(
                new Course(UUID.randomUUID(), "Curso", List.of("A")).deactivate()
        );
        when(repository.findByActive(false)).thenReturn(expected);

        assertEquals(expected, new ListCoursesService(repository).list(false));

        verify(repository).findByActive(false);
        verify(repository, never()).findAll();
    }
}
