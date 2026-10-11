package com.ricardo.materialsreturn.catalog.application.port.out;

import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseRepository {

    void save(Course course);

    List<Course> findAll();

    Optional<Course> findById(UUID id);

    boolean updateCompositionIfUnchanged(Course original, Course updated);

    boolean deactivateIfActive(UUID id);

    boolean reactivateIfInactive(UUID id);
    List<Course> findByActive(boolean active);
}
