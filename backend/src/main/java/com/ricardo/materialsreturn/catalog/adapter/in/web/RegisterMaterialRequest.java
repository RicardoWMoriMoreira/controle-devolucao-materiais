package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterMaterialRequest(

        @NotBlank(message = "Informe o codigo do material.")
        @Size(max = 100, message = "O codigo deve ter no maximo 100 caracteres.")
        String code,

        @NotBlank(message = "Informe a descricao do material.")
        String description,

        @NotNull(message = "Informe o tipo do material.")
        MaterialType type

) {}

