package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.application.port.in.DeactivateMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.ReactivateMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.ListMaterialsUseCase;
import com.ricardo.materialsreturn.catalog.application.port.in.RegisterMaterialUseCase;
import com.ricardo.materialsreturn.catalog.domain.Material;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/materials")
public class MaterialController {

    private final RegisterMaterialUseCase registerUseCase;
    private final ListMaterialsUseCase listUseCase;
    private final DeactivateMaterialUseCase deactivateUseCase;
    private final ReactivateMaterialUseCase reactivateUseCase;

    public MaterialController(
            RegisterMaterialUseCase registerUseCase,
            ListMaterialsUseCase listUseCase,
            DeactivateMaterialUseCase deactivateUseCase,
            ReactivateMaterialUseCase reactivateUseCase
    ) {
        this.registerUseCase = registerUseCase;
        this.listUseCase = listUseCase;
        this.deactivateUseCase = deactivateUseCase;
        this.reactivateUseCase = reactivateUseCase;
    }

    @PostMapping
    public ResponseEntity<MaterialResponse> register(
            @Valid @RequestBody RegisterMaterialRequest request
    ) {
        Material material = registerUseCase.register(
                request.code(), request.description(), request.type()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(MaterialResponse.from(material));
    }

    @GetMapping
    public List<MaterialResponse> list(@RequestParam(required = false) Boolean active) {
        return listUseCase.list(active).stream()
                .map(MaterialResponse::from)
                .toList();
    }

    @PostMapping("/{code}/reactivate")
    public ResponseEntity<Void> reactivate(@PathVariable String code) {
        reactivateUseCase.reactivate(code);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{code}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable String code) {
        deactivateUseCase.deactivate(code);
        return ResponseEntity.noContent().build();
    }
}

