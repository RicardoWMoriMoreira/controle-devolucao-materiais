package com.ricardo.materialsreturn.catalog.application.port.out;

import com.ricardo.materialsreturn.catalog.domain.Course;

public interface CourseRepository {

    void save(Course course);
}
