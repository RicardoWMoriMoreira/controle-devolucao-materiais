package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.application.port.in.RegisterCourseUseCase;
import com.ricardo.materialsreturn.catalog.domain.Course;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/courses")
public class CourseController {

    private final RegisterCourseUseCase registerUseCase;

    public CourseController(RegisterCourseUseCase registerUseCase) {
        this.registerUseCase = registerUseCase;
    }

    @PostMapping
    public ResponseEntity<CourseResponse> register(
            @Valid @RequestBody RegisterCourseRequest request
    ) {
        Course course = registerUseCase.register(
                request.name(),
                request.materialCodes()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CourseResponse.from(course));
    }
}
