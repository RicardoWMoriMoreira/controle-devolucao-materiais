package com.ricardo.materialsreturn.assistant.application.query;

import java.util.Objects;

public record QueryIntent(Action action, String numberSearch) {

    public QueryIntent {
        Objects.requireNonNull(action, "Acao obrigatoria.");
        Objects.requireNonNull(numberSearch, "Pesquisa obrigatoria.");

        numberSearch = numberSearch.strip();

        if (numberSearch.length() > 100) {
            throw new IllegalArgumentException("Pesquisa muito longa.");
        }

        if (action == Action.UNSUPPORTED && !numberSearch.isEmpty()) {
            throw new IllegalArgumentException(
                    "Acao nao suportada deve ter pesquisa vazia."
            );
        }
    }

    public enum Action {
        QUERY_PENDING,
        UNSUPPORTED
    }
}
