package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.exception.EventNotFoundException;
import com.ricardo.materialsreturn.events.application.port.in.CorrectEventQuantitiesUseCase;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import java.util.Objects;

public final class CorrectEventQuantitiesService
        implements CorrectEventQuantitiesUseCase {

    private final EventRepository repository;

    public CorrectEventQuantitiesService(EventRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public CourseEvent correct(
            String number,
            String materialCode,
            int receivedQuantity,
            int distributedQuantity
    ) {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Informe o numero do evento.");
        }

        CourseEvent original = repository.findByNumber(number.strip())
                .orElseThrow(EventNotFoundException::new);

        CourseEvent corrected = CourseEvent.restore(
                original.getNumber(),
                original.getCourseId(),
                original.getItems(),
                original.getReturnStatus()
        );

        corrected.correctQuantities(
                materialCode, receivedQuantity, distributedQuantity
        );

        if (!repository.correctIfUnchanged(original, corrected)) {
            throw new IllegalStateException(
                    "O evento mudou. Consulte seus dados antes de tentar novamente."
            );
        }

        return corrected;
    }
}
