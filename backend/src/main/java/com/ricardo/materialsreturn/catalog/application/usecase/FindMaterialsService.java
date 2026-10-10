package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.in.FindMaterialsUseCase;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class FindMaterialsService implements FindMaterialsUseCase {

    private final MaterialRepository repository;

    public FindMaterialsService(MaterialRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public List<Material> findByCodes(Set<String> codes) {
        if (codes == null) {
            throw new IllegalArgumentException("Informe os codigos dos materiais.");
        }

        for (String code : codes) {
            if (code == null || code.isBlank()) {
                throw new IllegalArgumentException("Codigo de material invalido.");
            }
        }

        Set<String> normalizedCodes = codes.stream()
                .map(String::strip)
                .collect(Collectors.toSet());

        if (normalizedCodes.isEmpty()) {
            return List.of();
        }

        return repository.findByCodes(normalizedCodes);
    }
}
