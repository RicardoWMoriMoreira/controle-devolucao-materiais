package com.ricardo.materialsreturn.assistant.adapter.out.ollama;

import com.ricardo.materialsreturn.assistant.application.query.QueryIntent;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OllamaQueryInterpreterTest {

    private final HttpClient http = mock(HttpClient.class);
    private final OllamaQueryInterpreter interpreter =
            new OllamaQueryInterpreter(
                    http,
                    URI.create("http://localhost:11434/api/chat")
            );

    @Test
    void shouldInterpretPendingQuery() throws Exception {
        respond(200, envelope(
                """
                {"action":"QUERY_PENDING","numberSearch":"270183"}
                """,
                "stop"
        ));

        var intent = interpreter.interpret("Pendencias do evento 270183?");

        assertEquals(QueryIntent.Action.QUERY_PENDING, intent.action());
        assertEquals("270183", intent.numberSearch());
    }

    @Test
    void shouldRecognizeUnsupportedRequest() throws Exception {
        respond(200, envelope(
                """
                {"action":"UNSUPPORTED","numberSearch":""}
                """,
                "stop"
        ));

        var intent = interpreter.interpret("Apague o evento.");

        assertEquals(QueryIntent.Action.UNSUPPORTED, intent.action());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "nao e um objeto",
            "{}",
            "{\"action\":\"DELETE\",\"numberSearch\":\"\"}",
            "{\"action\":\"QUERY_PENDING\"}",
            "{\"action\":\"QUERY_PENDING\",\"numberSearch\":123}",
            "{\"action\":\"UNSUPPORTED\",\"numberSearch\":\"123\"}",
            "{\"action\":\"QUERY_PENDING\",\"numberSearch\":\"\",\"extra\":true}"
    })
    void shouldRejectInvalidInterpretations(String content) throws Exception {
        respond(200, envelope(content, "stop"));

        assertThrows(
                IllegalStateException.class,
                () -> interpreter.interpret("Quais pendencias existem?")
        );
    }

    @Test
    void shouldRejectHttpFailure() throws Exception {
        respond(500, "{}");

        assertThrows(
                IllegalStateException.class,
                () -> interpreter.interpret("Quais pendencias existem?")
        );
    }

    @Test
    void shouldRejectTruncatedGeneration() throws Exception {
        respond(200, envelope(
                "{\"action\":\"QUERY_PENDING\",\"numberSearch\":\"\"}",
                "length"
        ));

        assertThrows(
                IllegalStateException.class,
                () -> interpreter.interpret("Quais pendencias existem?")
        );
    }

    @Test
    void shouldHandleConnectionFailure() throws Exception {
        when(http.send(
                any(HttpRequest.class),
                org.mockito.ArgumentMatchers
                        .<HttpResponse.BodyHandler<String>>any()
        )).thenThrow(new IOException("Falha simulada"));

        assertThrows(
                IllegalStateException.class,
                () -> interpreter.interpret("Quais pendencias existem?")
        );
    }

    @Test
    void shouldRejectInvalidInputBeforeCallingOllama() {
        assertThrows(
                IllegalArgumentException.class,
                () -> interpreter.interpret(" ")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> interpreter.interpret("x".repeat(1001))
        );

        verifyNoInteractions(http);
    }

    @Test
    void shouldPreserveInterruption() throws Exception {
        when(http.send(
                any(HttpRequest.class),
                org.mockito.ArgumentMatchers
                        .<HttpResponse.BodyHandler<String>>any()
        )).thenThrow(new InterruptedException("Interrupcao simulada"));

        try {
            assertThrows(
                    IllegalStateException.class,
                    () -> interpreter.interpret("Quais pendencias existem?")
            );
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    private String envelope(String content, String reason) {
        return JsonMapper.builder().build().writeValueAsString(Map.of(
                "done", true,
                "done_reason", reason,
                "message", Map.of("content", content)
        ));
    }

    @SuppressWarnings("unchecked")
    private void respond(int status, String body) throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);

        when(http.send(
                any(HttpRequest.class),
                org.mockito.ArgumentMatchers
                        .<HttpResponse.BodyHandler<String>>any()
        )).thenReturn(response);
    }
}
