package com.ricardo.materialsreturn.assistant.application.usecase;

import com.ricardo.materialsreturn.assistant.application.port.in.QueryPendingReturnsUseCase;
import com.ricardo.materialsreturn.assistant.application.port.out.QueryInterpreter;
import com.ricardo.materialsreturn.assistant.application.query.PendingReturnsAnswer;
import com.ricardo.materialsreturn.assistant.application.query.QueryIntent;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AskAssistantServiceTest {

    private final QueryInterpreter interpreter = mock(QueryInterpreter.class);
    private final QueryPendingReturnsUseCase pending =
            mock(QueryPendingReturnsUseCase.class);

    private final AskAssistantService service =
            new AskAssistantService(interpreter, pending);

    @Test
    void shouldQueryUsingNumberPresentInQuestion() {
        String question = "Pendencias do evento 270183?";

        when(interpreter.interpret(question)).thenReturn(
                new QueryIntent(QueryIntent.Action.QUERY_PENDING, "270183")
        );

        var data = emptyAnswer("270183");
        when(pending.query("270183")).thenReturn(data);

        var reply = service.ask(question);

        assertTrue(reply.supported());
        assertSame(data, reply.data());
        verify(pending).query("270183");
        verifyNoMoreInteractions(pending);
    }

    @Test
    void shouldExplainUnsupportedRequestWithoutQuerying() {
        String question = "Apague o evento.";

        when(interpreter.interpret(question)).thenReturn(
                new QueryIntent(QueryIntent.Action.UNSUPPORTED, "")
        );

        var reply = service.ask(question);

        assertFalse(reply.supported());
        assertNull(reply.data());
        assertFalse(reply.message().isBlank());
        verifyNoInteractions(pending);
    }

    @Test
    void shouldRejectNumberAbsentFromQuestion() {
        String question = "Quais materiais estao pendentes?";

        when(interpreter.interpret(question)).thenReturn(
                new QueryIntent(QueryIntent.Action.QUERY_PENDING, "999999")
        );

        var reply = service.ask(question);

        assertFalse(reply.supported());
        assertNull(reply.data());
        verifyNoInteractions(pending);
    }

    @Test
    void shouldReportEmptyResultForGeneralQuery() {
        String question = "Quais pendencias existem?";

        when(interpreter.interpret(question)).thenReturn(
                new QueryIntent(QueryIntent.Action.QUERY_PENDING, "")
        );
        when(pending.query("")).thenReturn(emptyAnswer(""));

        var reply = service.ask(question);

        assertTrue(reply.supported());
        assertEquals(0, reply.data().pendingEventCount());
        assertEquals(
                "Nenhum evento pendente encontrado para esta consulta.",
                reply.message()
        );
        verify(pending).query("");
    }

    @Test
    void shouldRejectInvalidInputBeforeInterpreting() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.ask(null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> service.ask(" ")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> service.ask("x".repeat(1001))
        );

        verifyNoInteractions(interpreter, pending);
    }

    @Test
    void shouldNotQueryWhenInterpretationFails() {
        String question = "Quais pendencias existem?";

        when(interpreter.interpret(question))
                .thenThrow(new IllegalStateException("Falha simulada"));

        assertThrows(
                IllegalStateException.class,
                () -> service.ask(question)
        );

        verifyNoInteractions(pending);
    }

    private PendingReturnsAnswer emptyAnswer(String search) {
        return new PendingReturnsAnswer(
                Instant.parse("2026-10-26T17:00:00Z"),
                search,
                0,
                List.of(),
                List.of()
        );
    }
}
