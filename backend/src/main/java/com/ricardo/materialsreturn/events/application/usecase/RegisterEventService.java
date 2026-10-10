package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.exception.DuplicateEventNumberException;
import com.ricardo.materialsreturn.events.application.port.in.RegisterEventUseCase;
import com.ricardo.materialsreturn.events.application.port.out.CourseCatalog;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.EventItem;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public final class RegisterEventService implements RegisterEventUseCase {

    private final EventRepository repository;
    private final CourseCatalog catalog;

    public RegisterEventService(
            EventRepository repository,
            CourseCatalog catalog
    ) {
        this.repository = Objects.requireNonNull(repository);
        this.catalog = Objects.requireNonNull(catalog);
    }

    @Override
    public CourseEvent register(
            String number,
            UUID courseId,
            List<EventItem> items
    ) {
        CourseEvent event = new CourseEvent(number, courseId, items);

        if (repository.existsByNumber(event.getNumber())) {
            throw new DuplicateEventNumberException();
        }

        var composition = catalog.findById(courseId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Curso nao cadastrado.")
                );

        if (!composition.active()) {
            throw new IllegalArgumentException(
                    "Curso inativo. Selecione um curso ativo."
            );
        }

        if (!composition.unavailableMaterialCodes().isEmpty()) {
            throw new IllegalArgumentException(
                    "O curso possui materiais inativos ou nao cadastrados: "
                            + String.join(", ", composition.unavailableMaterialCodes())
                            + ". Atualize a composicao do curso."
            );
        }

        var expectedCodes = new HashSet<>(composition.materialCodes());

        var registeredCodes = event.getItems().stream()
                .map(EventItem::getMaterialCode)
                .collect(Collectors.toSet());

        if (!expectedCodes.equals(registeredCodes)) {
            throw new IllegalArgumentException(
                    "Informe todos e somente os materiais previstos para o curso."
            );
        }

        repository.save(event);
        return event;
    }
}


