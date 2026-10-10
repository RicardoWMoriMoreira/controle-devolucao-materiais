package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.catalog.application.port.in.ListMaterialsUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.RegisterMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.RegisterCourseUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.usecase.ListMaterialsService;
import com.ricardo.materialsreturn.catalog.application.usecase.RegisterMaterialService;
import com.ricardo.materialsreturn.catalog.application.usecase.RegisterCourseService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogConfiguration {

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
    public RegisterCourseUseCase registerCourseUseCase(
            CourseRepository courses,
            MaterialRepository materials
    ) {
        return new RegisterCourseService(courses, materials);
    }
}
