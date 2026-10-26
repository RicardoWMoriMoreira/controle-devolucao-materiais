package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.assistant.application.port.in.QueryPendingReturnsUseCase;
import com.ricardo.materialsreturn.assistant.application.port.out.PendingReturnsSource;
import com.ricardo.materialsreturn.assistant.application.usecase.QueryPendingReturnsService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AssistantConfiguration {

    @Bean
    public QueryPendingReturnsUseCase queryPendingReturns(
            PendingReturnsSource source
    ) {
        return new QueryPendingReturnsService(
                source,
                Clock.systemUTC()
        );
    }
}
