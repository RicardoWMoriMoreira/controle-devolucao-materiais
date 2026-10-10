package com.ricardo.materialsreturn.events.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseCatalog {

    Optional<CourseComposition> findById(UUID courseId);

    record CourseComposition(UUID id, List<String> materialCodes) {

        public CourseComposition {
            materialCodes = List.copyOf(materialCodes);
        }
    }
}
