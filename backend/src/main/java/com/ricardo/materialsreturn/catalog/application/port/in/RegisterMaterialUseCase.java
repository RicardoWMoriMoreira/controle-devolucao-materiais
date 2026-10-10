package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;

public interface RegisterMaterialUseCase {

    Material register(String code, String description, MaterialType type);
}
