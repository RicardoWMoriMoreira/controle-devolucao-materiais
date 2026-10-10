package com.ricardo.materialsreturn.catalog.application.port.in;

import com.ricardo.materialsreturn.catalog.domain.Material;
import java.util.List;
import java.util.Set;

public interface FindMaterialsUseCase {

    List<Material> findByCodes(Set<String> codes);
}
