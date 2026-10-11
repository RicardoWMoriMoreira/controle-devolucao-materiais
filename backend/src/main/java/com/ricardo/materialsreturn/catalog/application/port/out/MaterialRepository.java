package com.ricardo.materialsreturn.catalog.application.port.out;

import com.ricardo.materialsreturn.catalog.domain.Material;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface MaterialRepository {

    boolean existsByCode(String code);

    void save(Material material);

    List<Material> findAll();

    List<Material> findByCodes(Set<String> codes);

    Optional<Material> findByCode(String code);

    boolean deactivateIfActive(String code);

    boolean reactivateIfInactive(String code);
    List<Material> findByActive(boolean active);
}
