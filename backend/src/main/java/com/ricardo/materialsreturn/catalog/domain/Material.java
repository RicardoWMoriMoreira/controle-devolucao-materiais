package com.ricardo.materialsreturn.catalog.domain;

public final class Material {

    private final String code;
    private final String description;
    private final MaterialType type;
    private final boolean active;

    public Material(String code, String description, MaterialType type) {
        this(code, description, type, true);
    }

    private Material(
            String code, String description, MaterialType type, boolean active
    ) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Informe o codigo do material.");
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Informe a descricao do material.");
        }

        if (type == null) {
            throw new IllegalArgumentException("Informe o tipo do material.");
        }

        if (code.strip().length() > 100) {
            throw new IllegalArgumentException(
                    "O codigo deve ter no maximo 100 caracteres."
            );
        }

        this.code = code.strip();
        this.description = description.strip();
        this.type = type;
        this.active = active;
    }

    public static Material restore(
            String code, String description, MaterialType type, boolean active
    ) {
        return new Material(code, description, type, active);
    }

    public Material deactivate() {
        return new Material(code, description, type, false);
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public MaterialType getType() {
        return type;
    }

    public boolean isActive() {
        return active;
    }
}
