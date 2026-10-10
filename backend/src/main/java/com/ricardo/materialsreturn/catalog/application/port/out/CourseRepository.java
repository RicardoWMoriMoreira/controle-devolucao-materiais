package com.ricardo.materialsreturn.catalog.application.port.out;

import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;

public interface CourseRepository {

    void save(Course course);

    List<Course> findAll();
}
