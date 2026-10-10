package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.events.domain.EventItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record EventItemRequest(

        @NotBlank(message = "Informe o codigo do material.")
        @Size(max = 100, message = "O codigo deve ter no maximo 100 caracteres.")
        String materialCode,

        @NotNull(message = "Informe a quantidade recebida.")
        @PositiveOrZero(message = "A quantidade recebida nao pode ser negativa.")
        Integer receivedQuantity,

        @NotNull(message = "Informe a quantidade entregue aos alunos.")
        @PositiveOrZero(message = "A quantidade entregue nao pode ser negativa.")
        Integer distributedQuantity

) {

    public EventItem toDomain() {
        return new EventItem(
                materialCode,
                receivedQuantity,
                distributedQuantity
        );
    }
}
