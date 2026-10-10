package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataMaterialRepository
        extends JpaRepository<MaterialJpaEntity, String> {
}
