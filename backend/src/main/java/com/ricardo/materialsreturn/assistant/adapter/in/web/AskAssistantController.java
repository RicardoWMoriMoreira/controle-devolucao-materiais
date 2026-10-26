package com.ricardo.materialsreturn.assistant.adapter.in.web;

import com.ricardo.materialsreturn.assistant.application.port.in.AskAssistantUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/assistant/ask")
@ConditionalOnProperty(
        name = "assistant.ai.enabled",
        havingValue = "true"
)
public class AskAssistantController {

    private final AskAssistantUseCase assistant;

    public AskAssistantController(AskAssistantUseCase assistant) {
        this.assistant = assistant;
    }

    @PostMapping
    public ResponseEntity<AskAssistantUseCase.Reply> ask(
            @Valid @RequestBody Question request
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(assistant.ask(request.question()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ProblemDetail> unavailable() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "O assistente esta indisponivel. Tente novamente mais tarde."
        );

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .cacheControl(CacheControl.noStore())
                .body(problem);
    }

    public record Question(
            @NotBlank
            @Size(max = 1000)
            String question
    ) {}
}
