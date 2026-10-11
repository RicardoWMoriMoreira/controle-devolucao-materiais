package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.in.ListCoursesUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;
import java.util.Objects;

public final class ListCoursesService implements ListCoursesUseCase {

    private final CourseRepository repository;

    public ListCoursesService(CourseRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public List<Course> list(Boolean active) {
        return active == null
                ? repository.findAll()
                : repository.findByActive(active);
    }
}
