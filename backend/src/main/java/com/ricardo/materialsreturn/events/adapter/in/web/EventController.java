package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.events.application.port.in.RegisterEventUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/events")
public class EventController {

    private final RegisterEventUseCase registerUseCase;

    public EventController(RegisterEventUseCase registerUseCase) {
        this.registerUseCase = registerUseCase;
    }

    @PostMapping
    public ResponseEntity<EventResponse> register(
            @Valid @RequestBody RegisterEventRequest request
    ) {
        var items = request.items().stream()
                .map(EventItemRequest::toDomain)
                .toList();

        var event = registerUseCase.register(
                request.number(),
                request.courseId(),
                items
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(EventResponse.from(event));
    }
}
