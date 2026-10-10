package com.ricardo.materialsreturn.events.adapter.out.catalog;

import com.ricardo.materialsreturn.catalog.application.port.in.FindCourseUseCase;
import com.ricardo.materialsreturn.events.application.port.out.CourseCatalog;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class CourseCatalogAdapter implements CourseCatalog {

    private final FindCourseUseCase findCourseUseCase;

    public CourseCatalogAdapter(FindCourseUseCase findCourseUseCase) {
        this.findCourseUseCase = findCourseUseCase;
    }

    @Override
    public Optional<CourseComposition> findById(UUID courseId) {
        return findCourseUseCase.findById(courseId)
                .map(course -> new CourseComposition(
                        course.getId(),
                        course.getMaterialCodes()
                ));
    }
}
