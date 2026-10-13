package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.CourseNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.in.UpdateCourseCompositionUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class UpdateCourseCompositionService
        implements UpdateCourseCompositionUseCase {

    private final CourseRepository courses;
    private final MaterialRepository materials;

    public UpdateCourseCompositionService(
            CourseRepository courses,
            MaterialRepository materials
    ) {
        this.courses = Objects.requireNonNull(courses);
        this.materials = Objects.requireNonNull(materials);
    }

    @Override
    public Course update(
            UUID courseId,
            List<String> materialCodes,
            List<String> expectedMaterialCodes
    ) {
        if (courseId == null) {
            throw new IllegalArgumentException("Informe o identificador do curso.");
        }

        Course original = courses.findById(courseId)
                .orElseThrow(CourseNotFoundException::new);

        if (expectedMaterialCodes == null) {
            throw new IllegalArgumentException("Informe a composicao original do curso.");
        }

        Course expected = original.withComposition(expectedMaterialCodes);

        if (!new HashSet<>(original.getMaterialCodes()).equals(
                new HashSet<>(expected.getMaterialCodes())
        )) {
            throw new IllegalStateException(
                    "A composicao mudou. Consulte o curso antes de tentar novamente."
            );
        }

        Course updated = original.withComposition(materialCodes);

        for (String code : updated.getMaterialCodes()) {
            var material = materials.findByCode(code)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Material nao cadastrado: " + code
                    ));

            if (!material.isActive()) {
                throw new IllegalArgumentException("Material inativo: " + code);
            }
        }

        if (!courses.updateCompositionIfUnchanged(original, updated)) {
            throw new IllegalStateException(
                    "A composicao mudou. Consulte o curso antes de tentar novamente."
            );
        }

        return updated;
    }
}
