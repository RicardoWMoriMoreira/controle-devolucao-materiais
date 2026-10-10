package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.application.port.in.ListCoursesUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.RegisterCourseUseCase;
import com.ricardo.materialsreturn.catalog.domain.Course;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/courses")
public class CourseController {

    private final RegisterCourseUseCase registerUseCase;
    private final ListCoursesUseCase listUseCase;

    public CourseController(
            RegisterCourseUseCase registerUseCase,
            ListCoursesUseCase listUseCase
    ) {
        this.registerUseCase = registerUseCase;
        this.listUseCase = listUseCase;
    }

    @PostMapping
    public ResponseEntity<CourseResponse> register(
            @Valid @RequestBody RegisterCourseRequest request
    ) {
        Course course = registerUseCase.register(
                request.name(), request.materialCodes()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CourseResponse.from(course));
    }

    @GetMapping
    public List<CourseResponse> list() {
        return listUseCase.list()
                .stream()
                .map(CourseResponse::from)
                .toList();
    }
}
