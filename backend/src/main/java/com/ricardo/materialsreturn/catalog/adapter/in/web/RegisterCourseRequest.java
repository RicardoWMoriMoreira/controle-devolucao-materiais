package com.ricardo.materialsreturn.catalog.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RegisterCourseRequest(

        @NotBlank(message = "Informe o nome do curso.")
        String name,

        @NotNull(message = "Informe a composicao do curso.")
        List<
                @NotBlank(message = "Informe um codigo de material valido.")
                @Size(max = 100, message = "O codigo deve ter no maximo 100 caracteres.")
                String
        > materialCodes

) {}
