package com.ricardo.materialsreturn.configuration;

import com.ricardo.materialsreturn.assistant.adapter.out.ollama.OllamaQueryInterpreter;
import com.ricardo.materialsreturn.assistant.application.port.in.AskAssistantUseCase;
import com.ricardo.materialsreturn.assistant.application.port.in.QueryPendingReturnsUseCase;
import com.ricardo.materialsreturn.assistant.application.port.out.QueryInterpreter;
import com.ricardo.materialsreturn.assistant.application.usecase.AskAssistantService;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(
        name = "assistant.ai.enabled",
        havingValue = "true"
)
public class AssistantAiConfiguration {

    @Bean
    public QueryInterpreter queryInterpreter(
            @Value("${assistant.ai.endpoint:http://localhost:11434/api/chat}")
            URI endpoint
    ) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        return new OllamaQueryInterpreter(http, endpoint);
    }

    @Bean
    public AskAssistantUseCase askAssistant(
            QueryInterpreter interpreter,
            QueryPendingReturnsUseCase pendingReturns
    ) {
        return new AskAssistantService(interpreter, pendingReturns);
    }
}
