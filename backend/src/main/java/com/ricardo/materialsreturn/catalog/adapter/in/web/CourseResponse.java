package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.domain.Course;
import java.util.List;
import java.util.UUID;

public record CourseResponse(
        UUID id,
        String name,
        List<String> materialCodes,
        boolean active
) {

    public static CourseResponse from(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getName(),
                course.getMaterialCodes(),
                course.isActive()
        );
    }
}
