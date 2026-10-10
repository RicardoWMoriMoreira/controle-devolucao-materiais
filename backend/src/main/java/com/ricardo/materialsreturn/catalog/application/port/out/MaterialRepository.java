package com.ricardo.materialsreturn.catalog.application.port.out;

import com.ricardo.materialsreturn.catalog.domain.Material;

public interface MaterialRepository {

    boolean existsByCode(String code);

    void save(Material material);
}
