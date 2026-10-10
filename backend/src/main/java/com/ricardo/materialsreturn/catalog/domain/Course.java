package com.ricardo.materialsreturn.catalog.domain;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

public final class Course {

    private final UUID id;
    private final String name;
    private final List<String> materialCodes;
    private final boolean active;

    public Course(UUID id, String name, List<String> materialCodes) {
        this(id, name, materialCodes, true);
    }

    private Course(
            UUID id, String name, List<String> materialCodes, boolean active
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Informe o identificador do curso.");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Informe o nome do curso.");
        }

        if (materialCodes == null) {
            throw new IllegalArgumentException("Informe a composicao do curso.");
        }

        for (String code : materialCodes) {
            if (code == null || code.isBlank()) {
                throw new IllegalArgumentException("Informe um codigo de material valido.");
            }

            if (code.strip().length() > 100) {
                throw new IllegalArgumentException("Codigo de material muito longo.");
            }
        }

        List<String> normalizedCodes = materialCodes.stream()
                .map(String::strip)
                .toList();

        if (new HashSet<>(normalizedCodes).size() != normalizedCodes.size()) {
            throw new IllegalArgumentException("Nao repita materiais na composicao.");
        }

        this.id = id;
        this.name = name.strip();
        this.materialCodes = List.copyOf(normalizedCodes);
        this.active = active;
    }

    public static Course restore(
            UUID id, String name, List<String> materialCodes, boolean active
    ) {
        return new Course(id, name, materialCodes, active);
    }

    public Course deactivate() {
        return new Course(id, name, materialCodes, false);
    }

    public Course withComposition(List<String> newMaterialCodes) {
        return new Course(id, name, newMaterialCodes, active);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<String> getMaterialCodes() {
        return materialCodes;
    }

    public boolean isActive() {
        return active;
    }
}
