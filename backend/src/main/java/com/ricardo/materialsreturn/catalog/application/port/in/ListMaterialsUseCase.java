package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Material;
import java.util.List;

public interface ListMaterialsUseCase {

    List<Material> list(Boolean active);

    default List<Material> list() {
        return list(null);
    }
}
