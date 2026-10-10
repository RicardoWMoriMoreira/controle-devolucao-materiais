package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.events.application.port.in.*;
import com.ricardo.materialsreturn.events.application.port.out.*;
import com.ricardo.materialsreturn.events.application.usecase.*;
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

    @Bean
    public ListEventsUseCase listEventsUseCase(EventRepository repository) {
        return new ListEventsService(repository);
    }

    @Bean
    public ConfirmEventReturnUseCase confirmEventReturnUseCase(
            EventRepository repository
    ) {
        return new ConfirmEventReturnService(repository);
    }

    @Bean
    public ReopenEventReturnUseCase reopenEventReturnUseCase(
            EventRepository repository
    ) {
        return new ReopenEventReturnService(repository);
    }

    @Bean
    public CorrectEventQuantitiesUseCase correctEventQuantitiesUseCase(
            EventRepository repository
    ) {
        return new CorrectEventQuantitiesService(repository);
    }
}
