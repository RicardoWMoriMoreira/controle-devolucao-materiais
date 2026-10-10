package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.in.RegisterCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class RegisterCourseService implements RegisterCourseUseCase {

    private final CourseRepository courseRepository;
    private final MaterialRepository materialRepository;

    public RegisterCourseService(
            CourseRepository courseRepository,
            MaterialRepository materialRepository
    ) {
        this.courseRepository = Objects.requireNonNull(courseRepository);
        this.materialRepository = Objects.requireNonNull(materialRepository);
    }

    @Override
    public Course register(String name, List<String> materialCodes) {
        Course course = new Course(UUID.randomUUID(), name, materialCodes);

        for (String code : course.getMaterialCodes()) {
            var material = materialRepository.findByCode(code)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Material nao cadastrado: " + code
                    ));

            if (!material.isActive()) {
                throw new IllegalArgumentException("Material inativo: " + code);
            }
        }

        courseRepository.save(course);
        return course;
    }
}
