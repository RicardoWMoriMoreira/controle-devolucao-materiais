package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.catalog.application.port.in.DeactivateMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.application.usecase.DeactivateMaterialService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MaterialActivationConfiguration {

    @Bean
    public DeactivateMaterialUseCase deactivateMaterialUseCase(
            MaterialRepository materials
    ) {
        return new DeactivateMaterialService(materials);
    }
}
