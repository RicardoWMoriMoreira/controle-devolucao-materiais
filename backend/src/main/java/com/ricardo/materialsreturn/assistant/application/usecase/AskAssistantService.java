package com.ricardo.materialsreturn.assistant.application.usecase;

import com.ricardo.materialsreturn.assistant.application.port.in.AskAssistantUseCase;
import com.ricardo.materialsreturn.assistant.application.port.in.QueryPendingReturnsUseCase;
import com.ricardo.materialsreturn.assistant.application.port.out.QueryInterpreter;
import com.ricardo.materialsreturn.assistant.application.query.QueryIntent;
import java.util.Locale;
import java.util.Objects;

public final class AskAssistantService implements AskAssistantUseCase {

    private final QueryInterpreter interpreter;
    private final QueryPendingReturnsUseCase pendingReturns;

    public AskAssistantService(
            QueryInterpreter interpreter,
            QueryPendingReturnsUseCase pendingReturns
    ) {
        this.interpreter = Objects.requireNonNull(interpreter);
        this.pendingReturns = Objects.requireNonNull(pendingReturns);
    }

    @Override
    public Reply ask(String question) {
        if (question == null || question.isBlank()
                || question.length() > 1000) {
            throw new IllegalArgumentException(
                    "A pergunta deve ter entre 1 e 1000 caracteres."
            );
        }

        QueryIntent intent = Objects.requireNonNull(
                interpreter.interpret(question),
                "Interpretacao ausente."
        );

        if (intent.action() == QueryIntent.Action.UNSUPPORTED) {
            return new Reply(
                    false,
                    "Posso consultar pendencias gerais ou pesquisar pelo numero "
                            + "do evento. Ainda nao filtro por curso, material "
                            + "ou data e nao altero cadastros.",
                    null
            );
        }

        String search = intent.numberSearch();

        if (!search.isEmpty()
                && !question.toLowerCase(Locale.ROOT)
                        .contains(search.toLowerCase(Locale.ROOT))) {
            return new Reply(
                    false,
                    "Nao consegui conferir o numero interpretado. "
                            + "Informe o numero do evento novamente.",
                    null
            );
        }

        var data = pendingReturns.query(search);

        String message = data.pendingEventCount() == 0
                ? "Nenhum evento pendente encontrado para esta consulta."
                : "Eventos pendentes encontrados: " + data.pendingEventCount()
                        + ". Confira os materiais e totais nos dados da resposta.";

        return new Reply(true, message, data);
    }
}
