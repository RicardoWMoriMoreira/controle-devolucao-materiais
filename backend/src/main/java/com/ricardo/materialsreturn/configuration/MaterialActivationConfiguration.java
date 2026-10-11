package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.catalog.application.port.in.DeactivateMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.ReactivateMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.application.usecase.DeactivateMaterialService;
import com.ricardo.materialsreturn.catalog.application.usecase.ReactivateMaterialService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MaterialActivationConfiguration {

    @Bean
    @ConditionalOnMissingBean(DeactivateMaterialUseCase.class)
    public DeactivateMaterialUseCase deactivateMaterialUseCase(
            MaterialRepository materials
    ) {
        return new DeactivateMaterialService(materials);
    }

    @Bean
    public ReactivateMaterialUseCase reactivateMaterialUseCase(
            MaterialRepository materials
    ) {
        return new ReactivateMaterialService(materials);
    }
}
