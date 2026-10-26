package com.ricardo.materialsreturn.assistant.adapter.out.ollama;

import com.ricardo.materialsreturn.assistant.application.port.out.QueryInterpreter;
import com.ricardo.materialsreturn.assistant.application.query.QueryIntent;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

public final class OllamaQueryInterpreter implements QueryInterpreter {

    private static final String SYSTEM_PROMPT = """
            Interprete perguntas sobre materiais pendentes de devolucao.
            Use QUERY_PENDING para consultar pendencias.
            Se houver numero de evento explicito, copie-o para numberSearch.
            Sem numero de evento, use numberSearch vazio.
            Use UNSUPPORTED para pedidos de alteracao, outros assuntos
            ou filtros indisponiveis, como curso, material e data.
            Para UNSUPPORTED, use numberSearch vazio, mesmo que o pedido
            mencione um numero de evento.
            Exemplo: Apague o evento 270183.
            Resposta: {"action":"UNSUPPORTED","numberSearch":""}
            Nao invente numeros nem responda com dados de eventos.
            Retorne somente o objeto solicitado.
            """;

    private final HttpClient http;
    private final URI endpoint;
    private final JsonMapper json = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    public OllamaQueryInterpreter(HttpClient http, URI endpoint) {
        this.http = Objects.requireNonNull(http);
        this.endpoint = Objects.requireNonNull(endpoint);
    }

    @Override
    public QueryIntent interpret(String question) {
        if (question == null || question.isBlank()
                || question.length() > 1000) {
            throw new IllegalArgumentException(
                    "A pergunta deve ter entre 1 e 1000 caracteres."
            );
        }

        var schema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "action", Map.of(
                                "type", "string",
                                "enum", List.of("QUERY_PENDING", "UNSUPPORTED")
                        ),
                        "numberSearch", Map.of(
                                "type", "string",
                                "description",
                                "Para UNSUPPORTED, retorne sempre uma string vazia. "
                                        + "Somente QUERY_PENDING pode conter numero de evento."
                        )
                ),
                "required", List.of("action", "numberSearch"),
                "additionalProperties", false
        );

        var body = Map.of(
                "model", "qwen3:1.7b",
                "think", false,
                "stream", false,
                "options", Map.of("temperature", 0, "num_predict", 128),
                "format", schema,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", question)
                )
        );

        var request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(
                        json.writeValueAsString(body)
                ))
                .build();

        try {
            var response = http.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200
                    || response.body().length() > 32768) {
                throw new IllegalStateException("Resposta invalida do Ollama.");
            }

            return parse(response.body());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Consulta ao modelo interrompida.", exception
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Nao foi possivel comunicar com o Ollama.", exception
            );
        }
    }

    private QueryIntent parse(String body) {
        try {
            Map<?, ?> response = json.readValue(body, Map.class);

            if (!Boolean.TRUE.equals(response.get("done"))
                    || !"stop".equals(response.get("done_reason"))
                    || !(response.get("message") instanceof Map<?, ?> message)
                    || !(message.get("content") instanceof String content)) {
                throw new IllegalArgumentException();
            }

            Map<?, ?> intent = json.readValue(content, Map.class);

            if (!intent.keySet().equals(Set.of("action", "numberSearch"))
                    || !(intent.get("action") instanceof String action)
                    || !(intent.get("numberSearch") instanceof String search)) {
                throw new IllegalArgumentException();
            }

            return new QueryIntent(QueryIntent.Action.valueOf(action), search);
        } catch (RuntimeException exception) {
            throw new IllegalStateException(
                    "O modelo retornou uma interpretacao invalida.", exception
            );
        }
    }
}
