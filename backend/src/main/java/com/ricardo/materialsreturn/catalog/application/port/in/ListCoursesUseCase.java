package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;

public interface ListCoursesUseCase {

    List<Course> list(Boolean active);

    default List<Course> list() {
        return list(null);
    }
}
