package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.events.application.port.in.FindEventUseCase;
import com.ricardo.materialsreturn.events.application.port.in.RegisterEventUseCase;
import com.ricardo.materialsreturn.events.application.port.out.CourseCatalog;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.application.usecase.FindEventService;
import com.ricardo.materialsreturn.events.application.usecase.RegisterEventService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EventConfiguration {

    @Bean
    public RegisterEventUseCase registerEventUseCase(
            EventRepository repository,
            CourseCatalog catalog
    ) {
        return new RegisterEventService(repository, catalog);
    }

    @Bean
    public FindEventUseCase findEventUseCase(EventRepository repository) {
        return new FindEventService(repository);
    }
}
