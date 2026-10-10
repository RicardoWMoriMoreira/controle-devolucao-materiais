package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Material;

public interface DeactivateMaterialUseCase {

    Material deactivate(String code);
}
