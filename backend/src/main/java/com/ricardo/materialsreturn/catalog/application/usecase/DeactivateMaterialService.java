package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.MaterialNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.in.DeactivateMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;

public class DeactivateMaterialService implements DeactivateMaterialUseCase {

    private final MaterialRepository materials;

    public DeactivateMaterialService(MaterialRepository materials) {
        this.materials = materials;
    }

    @Override
    public Material deactivate(String code) {
        if (code == null || code.isBlank() || code.strip().length() > 100) {
            throw new IllegalArgumentException("Informe um codigo de material valido.");
        }

        Material material = materials.findByCode(code.strip())
                .orElseThrow(MaterialNotFoundException::new);

        if (!material.isActive()) {
            throw new IllegalStateException("O material ja esta inativo.");
        }

        if (!materials.deactivateIfActive(material.getCode())) {
            throw new IllegalStateException(
                    "A situacao do material mudou. Consulte novamente."
            );
        }

        return material.deactivate();
    }
}
