package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.catalog.application.port.in.*;
import com.ricardo.materialsreturn.catalog.application.port.out.*;
import com.ricardo.materialsreturn.catalog.application.usecase.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogConfiguration {

    @Bean
    public ReactivateCourseUseCase reactivateCourseUseCase(
            CourseRepository repository
    ) {
        return new ReactivateCourseService(repository);
    }

    @Bean
    public RegisterMaterialUseCase registerMaterialUseCase(
            MaterialRepository repository
    ) {
        return new RegisterMaterialService(repository);
    }

    @Bean
    public ListMaterialsUseCase listMaterialsUseCase(
            MaterialRepository repository
    ) {
        return new ListMaterialsService(repository);
    }

    @Bean
    public FindMaterialsUseCase findMaterialsUseCase(
            MaterialRepository repository
    ) {
        return new FindMaterialsService(repository);
    }

    @Bean
    public RegisterCourseUseCase registerCourseUseCase(
            CourseRepository courses,
            MaterialRepository materials
    ) {
        return new RegisterCourseService(courses, materials);
    }

    @Bean
    public ListCoursesUseCase listCoursesUseCase(
            CourseRepository repository
    ) {
        return new ListCoursesService(repository);
    }

    @Bean
    public FindCourseUseCase findCourseUseCase(
            CourseRepository repository
    ) {
        return new FindCourseService(repository);
    }

    @Bean
    public UpdateCourseCompositionUseCase updateCourseCompositionUseCase(
            CourseRepository courses,
            MaterialRepository materials
    ) {
        return new UpdateCourseCompositionService(courses, materials);
    }
}
