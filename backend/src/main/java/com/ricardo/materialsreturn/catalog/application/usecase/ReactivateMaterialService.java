package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.MaterialNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.in.ReactivateMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import java.util.Objects;

public final class ReactivateMaterialService implements ReactivateMaterialUseCase {

    private final MaterialRepository materials;

    public ReactivateMaterialService(MaterialRepository materials) {
        this.materials = Objects.requireNonNull(materials);
    }

    @Override
    public void reactivate(String code) {
        if (code == null || code.isBlank() || code.strip().length() > 100) {
            throw new IllegalArgumentException("Informe um codigo de material valido.");
        }

        var material = materials.findByCode(code.strip())
                .orElseThrow(MaterialNotFoundException::new);

        if (material.isActive()) {
            throw new IllegalStateException("O material ja esta ativo.");
        }

        if (!materials.reactivateIfInactive(material.getCode())) {
            throw new IllegalStateException(
                    "A situacao do material mudou. Consulte novamente."
            );
        }
    }
}
