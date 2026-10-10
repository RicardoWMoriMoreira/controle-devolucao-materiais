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

    @Column(name = "active", nullable = false)
    private boolean active;

    protected MaterialJpaEntity() {
    }

    public MaterialJpaEntity(Material material) {
        this.code = material.getCode();
        this.description = material.getDescription();
        this.type = material.getType();
        this.active = material.isActive();
    }

    public Material toDomain() {
        return Material.restore(code, description, type, active);
    }
}
