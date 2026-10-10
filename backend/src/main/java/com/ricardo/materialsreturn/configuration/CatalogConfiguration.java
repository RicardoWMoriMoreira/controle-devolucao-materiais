package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.catalog.application.port.in.RegisterMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.application.usecase.RegisterMaterialService;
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
}
