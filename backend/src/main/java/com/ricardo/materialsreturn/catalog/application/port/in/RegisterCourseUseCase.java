package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;

public interface RegisterCourseUseCase {

    Course register(String name, List<String> materialCodes);
}
