package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.exception.EventNotFoundException;
import com.ricardo.materialsreturn.events.application.port.in.CorrectEventQuantitiesUseCase;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.EventItem;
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
            int distributedQuantity,
            int expectedReceivedQuantity,
            int expectedDistributedQuantity
    ) {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Informe o numero do evento.");
        }

        EventItem expected = new EventItem(
                materialCode, expectedReceivedQuantity, expectedDistributedQuantity
        );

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

        EventItem current = original.getItems().stream()
                .filter(item -> item.getMaterialCode().equals(expected.getMaterialCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "O material nao pertence ao evento."
                ));

        if (current.getReceivedQuantity() != expected.getReceivedQuantity()
                || current.getDistributedQuantity() != expected.getDistributedQuantity()) {
            throw new IllegalStateException(
                    "As quantidades mudaram. Consulte o evento antes de tentar novamente."
            );
        }

        if (!repository.correctIfUnchanged(original, corrected)) {
            throw new IllegalStateException(
                    "O evento mudou. Consulte seus dados antes de tentar novamente."
            );
        }

        return corrected;
    }
}
