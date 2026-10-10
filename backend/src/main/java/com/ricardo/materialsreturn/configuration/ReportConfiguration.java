package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.events.application.port.in.*;
import com.ricardo.materialsreturn.events.application.port.out.*;
import com.ricardo.materialsreturn.events.application.usecase.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReportConfiguration {

    @Bean
    public PrepareEventReportUseCase prepareEventReportUseCase(
            EventRepository events,
            ReportCatalog catalog
    ) {
        return new PrepareEventReportService(events, catalog);
    }

    @Bean
    public GenerateEventReportUseCase generateEventReportUseCase(
            PrepareEventReportUseCase preparation,
            EventReportPdfGenerator generator
    ) {
        return new GenerateEventReportService(preparation, generator);
    }
}
