package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.port.in.FindEventUseCase;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import java.util.Objects;
import java.util.Optional;

public final class FindEventService implements FindEventUseCase {

    private final EventRepository repository;

    public FindEventService(EventRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public Optional<CourseEvent> findByNumber(String number) {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Informe o numero do evento.");
        }

        return repository.findByNumber(number.strip());
    }
}
