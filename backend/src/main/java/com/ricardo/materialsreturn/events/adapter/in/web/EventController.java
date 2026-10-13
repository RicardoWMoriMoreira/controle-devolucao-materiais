package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.events.application.port.in.*;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/events")
public class EventController {

    private final RegisterEventUseCase registerUseCase;
    private final FindEventUseCase findUseCase;
    private final ListEventsUseCase listUseCase;
    private final ConfirmEventReturnUseCase confirmUseCase;
    private final ReopenEventReturnUseCase reopenUseCase;
    private final CorrectEventQuantitiesUseCase correctUseCase;

    public EventController(
            RegisterEventUseCase registerUseCase,
            FindEventUseCase findUseCase,
            ListEventsUseCase listUseCase,
            ConfirmEventReturnUseCase confirmUseCase,
            ReopenEventReturnUseCase reopenUseCase,
            CorrectEventQuantitiesUseCase correctUseCase
    ) {
        this.registerUseCase = registerUseCase;
        this.findUseCase = findUseCase;
        this.listUseCase = listUseCase;
        this.confirmUseCase = confirmUseCase;
        this.reopenUseCase = reopenUseCase;
        this.correctUseCase = correctUseCase;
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
                findUseCase.findByNumber(number).map(EventResponse::from)
        );
    }

    @GetMapping
    public List<EventResponse> list(
            @RequestParam(required = false) ReturnStatus status
    ) {
        return listUseCase.list(status).stream()
                .map(EventResponse::from)
                .toList();
    }

    @PostMapping("/{number}/return")
    public EventResponse confirmReturn(@PathVariable String number) {
        return EventResponse.from(confirmUseCase.confirm(number));
    }

    @PostMapping("/{number}/return/reopen")
    public EventResponse reopenReturn(@PathVariable String number) {
        return EventResponse.from(reopenUseCase.reopen(number));
    }

    @PatchMapping("/{number}/items/{materialCode}/quantities")
    public EventResponse correctQuantities(
            @PathVariable String number,
            @PathVariable String materialCode,
            @Valid @RequestBody CorrectEventQuantitiesRequest request
    ) {
        return EventResponse.from(correctUseCase.correct(
                number,
                materialCode,
                request.receivedQuantity(),
                request.distributedQuantity(),
                request.expectedReceivedQuantity(),
                request.expectedDistributedQuantity()
        ));
    }
}
