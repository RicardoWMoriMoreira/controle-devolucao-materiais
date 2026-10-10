package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import jakarta.persistence.*;

@Entity
@Table(name = "materials")
public class MaterialJpaEntity {

    @Id
    @Column(name = "code", nullable = false, length = 100)
    private String code;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private MaterialType type;

    protected MaterialJpaEntity() {
    }

    public MaterialJpaEntity(Material material) {
        this.code = material.getCode();
        this.description = material.getDescription();
        this.type = material.getType();
    }

    public Material toDomain() {
        return new Material(code, description, type);
    }
}
