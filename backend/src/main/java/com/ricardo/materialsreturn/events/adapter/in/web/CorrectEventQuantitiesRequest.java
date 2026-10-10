package com.ricardo.materialsreturn.events.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CorrectEventQuantitiesRequest(

        @NotNull(message = "Informe a quantidade recebida.")
        @PositiveOrZero(message = "A quantidade recebida nao pode ser negativa.")
        Integer receivedQuantity,

        @NotNull(message = "Informe a quantidade entregue aos alunos.")
        @PositiveOrZero(message = "A quantidade entregue nao pode ser negativa.")
        Integer distributedQuantity

) {}
