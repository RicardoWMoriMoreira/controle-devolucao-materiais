package com.ricardo.materialsreturn.events.adapter.out.catalog;

import com.ricardo.materialsreturn.catalog.application.port.in.FindCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.FindMaterialsUseCase;
import com.ricardo.materialsreturn.events.application.port.out.ReportCatalog;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ReportCatalogAdapter implements ReportCatalog {

    private final FindCourseUseCase courses;
    private final FindMaterialsUseCase materials;

    public ReportCatalogAdapter(
            FindCourseUseCase courses,
            FindMaterialsUseCase materials
    ) {
        this.courses = courses;
        this.materials = materials;
    }

    @Override
    public Optional<String> findCourseName(UUID courseId) {
        return courses.findById(courseId)
                .map(course -> course.getName());
    }

    @Override
    public Map<String, String> findMaterialDescriptions(Set<String> codes) {
        return materials.findByCodes(codes).stream()
                .collect(Collectors.toUnmodifiableMap(
                        material -> material.getCode(),
                        material -> material.getDescription()
                ));
    }
}
