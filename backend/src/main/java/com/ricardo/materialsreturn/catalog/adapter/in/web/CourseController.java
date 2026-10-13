package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.application.port.in.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/courses")
public class CourseController {

    private final RegisterCourseUseCase registerUseCase;
    private final ListCoursesUseCase listUseCase;
    private final UpdateCourseCompositionUseCase updateUseCase;
    private final DeactivateCourseUseCase deactivateUseCase;
    private final ReactivateCourseUseCase reactivateUseCase;

    public CourseController(
            RegisterCourseUseCase registerUseCase,
            ListCoursesUseCase listUseCase,
            UpdateCourseCompositionUseCase updateUseCase,
            DeactivateCourseUseCase deactivateUseCase,
            ReactivateCourseUseCase reactivateUseCase
    ) {
        this.registerUseCase = registerUseCase;
        this.listUseCase = listUseCase;
        this.updateUseCase = updateUseCase;
        this.deactivateUseCase = deactivateUseCase;
        this.reactivateUseCase = reactivateUseCase;
    }

    @PostMapping
    public ResponseEntity<CourseResponse> register(
            @Valid @RequestBody RegisterCourseRequest request
    ) {
        var course = registerUseCase.register(
                request.name(), request.materialCodes()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CourseResponse.from(course));
    }

    @GetMapping
    public List<CourseResponse> list(@RequestParam(required = false) Boolean active) {
        return listUseCase.list(active).stream()
                .map(CourseResponse::from)
                .toList();
    }

    @PutMapping("/{id}/composition")
    public CourseResponse updateComposition(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCourseCompositionRequest request
    ) {
        return CourseResponse.from(
                updateUseCase.update(
                        id, request.materialCodes(), request.expectedMaterialCodes()
                )
        );
    }

    @PostMapping("/{id}/reactivate")
    public ResponseEntity<Void> reactivate(@PathVariable UUID id) {
        reactivateUseCase.reactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        deactivateUseCase.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
