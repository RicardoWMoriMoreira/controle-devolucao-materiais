package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.UUID;

public interface DeactivateCourseUseCase {

    Course deactivate(UUID id);
}
