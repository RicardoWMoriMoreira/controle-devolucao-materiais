package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.Optional;
import java.util.UUID;

public interface FindCourseUseCase {

    Optional<Course> findById(UUID id);
}
