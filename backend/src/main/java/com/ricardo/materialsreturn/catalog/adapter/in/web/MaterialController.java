package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.application.port.in.RegisterMaterialUseCase;
import com.ricardo.materialsreturn.catalog.domain.Material;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/materials")
public class MaterialController {

    private final RegisterMaterialUseCase useCase;

    public MaterialController(RegisterMaterialUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping
    public ResponseEntity<MaterialResponse> register(
            @Valid @RequestBody RegisterMaterialRequest request
    ) {
        Material material = useCase.register(
                request.code(),
                request.description(),
                request.type()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(MaterialResponse.from(material));
    }
}
