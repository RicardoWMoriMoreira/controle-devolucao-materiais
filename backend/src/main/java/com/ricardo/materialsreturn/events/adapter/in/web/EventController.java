package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.events.application.port.in.FindEventUseCase;
import com.ricardo.materialsreturn.events.application.port.in.RegisterEventUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/events")
public class EventController {

    private final RegisterEventUseCase registerUseCase;
    private final FindEventUseCase findUseCase;

    public EventController(
            RegisterEventUseCase registerUseCase,
            FindEventUseCase findUseCase
    ) {
        this.registerUseCase = registerUseCase;
        this.findUseCase = findUseCase;
    }

    @PostMapping
    public ResponseEntity<EventResponse> register(
            @Valid @RequestBody RegisterEventRequest request
    ) {
        var items = request.items().stream()
                .map(EventItemRequest::toDomain)
                .toList();

        var event = registerUseCase.register(
                request.number(), request.courseId(), items
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(EventResponse.from(event));
    }

    @GetMapping("/{number}")
    public ResponseEntity<EventResponse> findByNumber(
            @PathVariable String number
    ) {
        return ResponseEntity.of(
                findUseCase.findByNumber(number)
                        .map(EventResponse::from)
        );
    }
}
