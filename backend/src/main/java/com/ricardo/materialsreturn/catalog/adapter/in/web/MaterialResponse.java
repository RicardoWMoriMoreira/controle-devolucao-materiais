package com.ricardo.materialsreturn.catalog.adapter.in.web;

import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;

public record MaterialResponse(
        String code,
        String description,
        MaterialType type,
        boolean active
) {

    public static MaterialResponse from(Material material) {
        return new MaterialResponse(
                material.getCode(),
                material.getDescription(),
                material.getType(),
                material.isActive()
        );
    }
}
