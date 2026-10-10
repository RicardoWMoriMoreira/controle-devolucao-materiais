package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.in.FindCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class FindCourseService implements FindCourseUseCase {

    private final CourseRepository repository;

    public FindCourseService(CourseRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public Optional<Course> findById(UUID id) {
        Objects.requireNonNull(id, "Informe o identificador do curso.");
        return repository.findById(id);
    }
}
