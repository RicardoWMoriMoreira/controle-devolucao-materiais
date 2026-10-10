package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.CourseNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.in.DeactivateCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.Objects;
import java.util.UUID;

public final class DeactivateCourseService implements DeactivateCourseUseCase {

    private final CourseRepository courses;

    public DeactivateCourseService(CourseRepository courses) {
        this.courses = Objects.requireNonNull(courses);
    }

    @Override
    public Course deactivate(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("Informe o identificador do curso.");
        }

        Course course = courses.findById(id)
                .orElseThrow(CourseNotFoundException::new);

        if (!course.isActive()) {
            throw new IllegalStateException("O curso ja esta inativo.");
        }

        if (!courses.deactivateIfActive(id)) {
            throw new IllegalStateException(
                    "A situacao do curso mudou. Consulte novamente."
            );
        }

        return course.deactivate();
    }
}
