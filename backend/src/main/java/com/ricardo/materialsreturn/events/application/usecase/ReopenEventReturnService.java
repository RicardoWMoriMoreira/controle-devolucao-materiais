package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.exception.EventNotFoundException;
import com.ricardo.materialsreturn.events.application.port.in.ReopenEventReturnUseCase;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import java.util.Objects;

public final class ReopenEventReturnService implements ReopenEventReturnUseCase {

    private final EventRepository repository;

    public ReopenEventReturnService(EventRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public CourseEvent reopen(String number) {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Informe o numero do evento.");
        }

        CourseEvent event = repository.findByNumber(number.strip())
                .orElseThrow(EventNotFoundException::new);

        event.reopenReturn();

        if (!repository.reopenReturnIfDelivered(event.getNumber())) {
            throw new IllegalStateException(
                    "O evento mudou. Consulte seus dados antes de tentar novamente."
            );
        }

        return event;
    }
}
