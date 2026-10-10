package com.ricardo.materialsreturn.events.application.usecase;

import com.ricardo.materialsreturn.events.application.exception.EventNotFoundException;
import com.ricardo.materialsreturn.events.application.port.in.ConfirmEventReturnUseCase;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import java.util.Objects;

public final class ConfirmEventReturnService implements ConfirmEventReturnUseCase {

    private final EventRepository repository;

    public ConfirmEventReturnService(EventRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public CourseEvent confirm(String number) {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Informe o numero do evento.");
        }

        CourseEvent event = repository.findByNumber(number.strip())
                .orElseThrow(EventNotFoundException::new);

        event.confirmReturn();

        if (!repository.confirmReturnIfPending(event.getNumber())) {
            throw new IllegalStateException(
                    "O evento mudou. Consulte seus dados antes de tentar novamente."
            );
        }

        return event;
    }
}
