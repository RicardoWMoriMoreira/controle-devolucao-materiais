package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.in.RegisterMaterialUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.application.exception.DuplicateMaterialCodeException;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;

public final class RegisterMaterialService implements RegisterMaterialUseCase {

    private final MaterialRepository repository;

    public RegisterMaterialService(MaterialRepository repository) {
        this.repository = java.util.Objects.requireNonNull(repository);
    }

    @Override
    public Material register(String code, String description, MaterialType type) {
        Material material = new Material(code, description, type);

        if (repository.existsByCode(material.getCode())) {
            throw new DuplicateMaterialCodeException();
        }

        repository.save(material);

        return material;
    }
}

