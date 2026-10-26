package com.ricardo.materialsreturn.assistant.application.usecase;

import com.ricardo.materialsreturn.assistant.application.port.in.QueryPendingReturnsUseCase;
import com.ricardo.materialsreturn.assistant.application.port.out.PendingReturnsSource;
import com.ricardo.materialsreturn.assistant.application.port.out.PendingReturnsSource.PendingEvent;
import com.ricardo.materialsreturn.assistant.application.query.PendingReturnsAnswer;
import com.ricardo.materialsreturn.assistant.application.query.PendingReturnsAnswer.MaterialTotal;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeMap;

public final class QueryPendingReturnsService
        implements QueryPendingReturnsUseCase {

    private final PendingReturnsSource source;
    private final Clock clock;

    public QueryPendingReturnsService(
            PendingReturnsSource source,
            Clock clock
    ) {
        this.source = Objects.requireNonNull(source);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public PendingReturnsAnswer query(String numberSearch) {
        String search = numberSearch == null
                ? ""
                : numberSearch.strip();

        if (search.length() > 100) {
            throw new IllegalArgumentException(
                    "A pesquisa deve ter no maximo 100 caracteres."
            );
        }

        search = search.toLowerCase(Locale.ROOT);

        List<PendingEvent> events = source.findPending(search).stream()
                .map(event -> new PendingEvent(
                        event.eventNumber(),
                        event.courseName(),
                        event.items().stream()
                                .filter(item -> item.quantity() > 0)
                                .toList()
                ))
                .filter(event -> !event.items().isEmpty())
                .sorted(Comparator.comparing(PendingEvent::eventNumber))
                .toList();

        var totals = new TreeMap<String, MaterialTotal>();

        for (PendingEvent event : events) {
            for (var item : event.items()) {
                MaterialTotal previous = totals.get(item.materialCode());

                long quantity = Math.addExact(
                        previous == null ? 0L : previous.quantity(),
                        (long) item.quantity()
                );

                totals.put(
                        item.materialCode(),
                        new MaterialTotal(
                                item.materialCode(),
                                item.description(),
                                quantity
                        )
                );
            }
        }

        return new PendingReturnsAnswer(
                clock.instant(),
                search,
                events.size(),
                events,
                List.copyOf(totals.values())
        );
    }
}
