package com.ricardo.materialsreturn.catalog.application.port.out;

import com.ricardo.materialsreturn.catalog.domain.Material;
import java.util.List;

public interface MaterialRepository {

    boolean existsByCode(String code);

    void save(Material material);

    List<Material> findAll();
}
