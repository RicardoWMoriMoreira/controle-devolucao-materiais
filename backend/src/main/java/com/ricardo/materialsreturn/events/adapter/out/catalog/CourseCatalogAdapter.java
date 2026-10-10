package com.ricardo.materialsreturn.events.adapter.out.catalog;

import com.ricardo.materialsreturn.catalog.application.port.in.FindCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.FindMaterialsUseCase;
import com.ricardo.materialsreturn.events.application.port.out.CourseCatalog;
import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class CourseCatalogAdapter implements CourseCatalog {

    private final FindCourseUseCase courses;
    private final FindMaterialsUseCase materials;

    public CourseCatalogAdapter(
            FindCourseUseCase courses,
            FindMaterialsUseCase materials
    ) {
        this.courses = courses;
        this.materials = materials;
    }

    @Override
    public Optional<CourseComposition> findById(UUID courseId) {
        return courses.findById(courseId).map(course -> {
            var codes = course.getMaterialCodes();

            var activeCodes = materials.findByCodes(new HashSet<>(codes))
                    .stream()
                    .filter(material -> material.isActive())
                    .map(material -> material.getCode())
                    .collect(Collectors.toSet());

            var unavailable = codes.stream()
                    .filter(code -> !activeCodes.contains(code))
                    .toList();

            return new CourseComposition(course.getId(), codes, unavailable, course.isActive());
        });
    }
}

