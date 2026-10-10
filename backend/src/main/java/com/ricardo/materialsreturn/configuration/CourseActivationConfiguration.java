package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.catalog.application.port.in.DeactivateCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.usecase.DeactivateCourseService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CourseActivationConfiguration {

    @Bean
    public DeactivateCourseUseCase deactivateCourseUseCase(
            CourseRepository courses
    ) {
        return new DeactivateCourseService(courses);
    }
}
