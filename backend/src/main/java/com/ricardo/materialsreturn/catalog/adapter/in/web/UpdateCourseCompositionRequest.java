package com.ricardo.materialsreturn.catalog.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateCourseCompositionRequest(

        @NotNull(message = "Informe a composicao do curso.")
        List<
                @NotBlank(message = "Informe um codigo de material valido.")
                @Size(max = 100, message = "O codigo deve ter no maximo 100 caracteres.")
                String
        > materialCodes,

        @NotNull(message = "Informe a composicao original do curso.")
        List<
                @NotBlank(message = "Informe um codigo de material original valido.")
                @Size(max = 100, message = "O codigo deve ter no maximo 100 caracteres.")
                String
        > expectedMaterialCodes

) {}
