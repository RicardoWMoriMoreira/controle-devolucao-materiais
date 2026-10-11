package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.CourseNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.in.ReactivateCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import java.util.Objects;
import java.util.UUID;

public final class ReactivateCourseService implements ReactivateCourseUseCase {

    private final CourseRepository courses;

    public ReactivateCourseService(CourseRepository courses) {
        this.courses = Objects.requireNonNull(courses);
    }

    @Override
    public void reactivate(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("Informe o identificador do curso.");
        }

        var course = courses.findById(id)
                .orElseThrow(CourseNotFoundException::new);

        if (course.isActive()) {
            throw new IllegalStateException("O curso ja esta ativo.");
        }

        if (!courses.reactivateIfInactive(id)) {
            throw new IllegalStateException(
                    "A situacao do curso mudou. Consulte novamente."
            );
        }
    }
}
