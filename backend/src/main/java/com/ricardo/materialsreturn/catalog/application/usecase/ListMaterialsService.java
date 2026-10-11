package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.in.ListMaterialsUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import java.util.List;
import java.util.Objects;

public final class ListMaterialsService implements ListMaterialsUseCase {

    private final MaterialRepository repository;

    public ListMaterialsService(MaterialRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public List<Material> list(Boolean active) {
        return active == null
                ? repository.findAll()
                : repository.findByActive(active);
    }
}
