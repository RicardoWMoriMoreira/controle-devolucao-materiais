package com.ricardo.materialsreturn.events.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record RegisterEventRequest(

        @NotBlank(message = "Informe o numero do evento.")
        String number,

        @NotNull(message = "Selecione o curso.")
        UUID courseId,

        @NotEmpty(message = "Informe pelo menos um material.")
        List<@NotNull @Valid EventItemRequest> items

) {}
