package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;
import java.util.UUID;

public interface UpdateCourseCompositionUseCase {

    Course update(
            UUID courseId,
            List<String> materialCodes,
            List<String> expectedMaterialCodes
    );
}
