package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.port.in.ListEventsUseCase;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import java.util.List;
import java.util.Objects;

public final class ListEventsService implements ListEventsUseCase {

    private final EventRepository repository;

    public ListEventsService(EventRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public List<CourseEvent> list(ReturnStatus status) {
        return repository.findAll(status);
    }
}
