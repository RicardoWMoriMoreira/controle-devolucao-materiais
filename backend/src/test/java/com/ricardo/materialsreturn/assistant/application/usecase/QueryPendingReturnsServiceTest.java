package com.ricardo.materialsreturn.assistant.application.usecase;

import com.ricardo.materialsreturn.assistant.application.port.out.PendingReturnsSource.PendingEvent;
import com.ricardo.materialsreturn.assistant.application.port.out.PendingReturnsSource.PendingItem;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QueryPendingReturnsServiceTest {

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-10-26T16:00:00Z"),
            ZoneOffset.UTC
    );

    @Test
    void shouldSumMaterialsAcrossEvents() {
        var service = new QueryPendingReturnsService(search -> List.of(
                new PendingEvent("002", "Curso B", List.of(
                        new PendingItem("A", "Apostila", 5)
                )),
                new PendingEvent("001", "Curso A", List.of(
                        new PendingItem("A", "Apostila", 3),
                        new PendingItem("B", "Kit", 2)
                ))
        ), clock);

        var answer = service.query(null);

        assertEquals(2, answer.pendingEventCount());
        assertEquals("A", answer.materialTotals().get(0).materialCode());
        assertEquals(8L, answer.materialTotals().get(0).quantity());
        assertEquals("B", answer.materialTotals().get(1).materialCode());
        assertEquals(2L, answer.materialTotals().get(1).quantity());
        assertEquals("001", answer.events().get(0).eventNumber());
        assertEquals(clock.instant(), answer.generatedAt());
    }

    @Test
    void shouldIgnoreItemsWithoutPositiveBalance() {
        var service = new QueryPendingReturnsService(search -> List.of(
                new PendingEvent("001", "Curso A", List.of(
                        new PendingItem("A", "Apostila", 0),
                        new PendingItem("B", "Kit", 2)
                )),
                new PendingEvent("002", "Curso B", List.of(
                        new PendingItem("A", "Apostila", 0)
                ))
        ), clock);

        var answer = service.query("");

        assertEquals(1, answer.pendingEventCount());
        assertEquals(1, answer.events().get(0).items().size());
        assertEquals(1, answer.materialTotals().size());
        assertEquals("B", answer.materialTotals().get(0).materialCode());
        assertEquals(2L, answer.materialTotals().get(0).quantity());
    }

    @Test
    void shouldHandleEmptyResult() {
        var service = new QueryPendingReturnsService(
                search -> List.of(),
                clock
        );

        var answer = service.query(null);

        assertEquals("", answer.numberSearch());
        assertEquals(0, answer.pendingEventCount());
        assertTrue(answer.events().isEmpty());
        assertTrue(answer.materialTotals().isEmpty());
    }

    @Test
    void shouldNormalizeSearchBeforeCallingSource() {
        var captured = new AtomicReference<String>();

        var service = new QueryPendingReturnsService(search -> {
            captured.set(search);
            return List.of();
        }, clock);

        var answer = service.query("  EV-01  ");

        assertEquals("ev-01", answer.numberSearch());
        assertEquals("ev-01", captured.get());
    }

    @Test
    void shouldRejectLongSearchBeforeCallingSource() {
        var service = new QueryPendingReturnsService(search -> {
            fail("A fonte nao deve ser consultada para entrada invalida.");
            return List.of();
        }, clock);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.query("x".repeat(101))
        );
    }

    @Test
    void shouldSupportLargeTotalsAndProtectResponseLists() {
        var service = new QueryPendingReturnsService(search -> List.of(
                new PendingEvent("001", "Curso A", List.of(
                        new PendingItem("M", "Kit", Integer.MAX_VALUE)
                )),
                new PendingEvent("002", "Curso B", List.of(
                        new PendingItem("M", "Kit", Integer.MAX_VALUE)
                ))
        ), clock);

        var answer = service.query(null);

        assertEquals(
                4294967294L,
                answer.materialTotals().get(0).quantity()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> answer.events().clear()
        );
        assertThrows(
                UnsupportedOperationException.class,
                () -> answer.materialTotals().clear()
        );
        assertThrows(
                UnsupportedOperationException.class,
                () -> answer.events().get(0).items().clear()
        );
    }
}
