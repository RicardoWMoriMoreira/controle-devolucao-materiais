package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MaterialPersistenceAdapter implements MaterialRepository {

    private final SpringDataMaterialRepository repository;
    private final EntityManager entityManager;

    public MaterialPersistenceAdapter(
            SpringDataMaterialRepository repository,
            EntityManager entityManager
    ) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public boolean existsByCode(String code) {
        return repository.existsById(code);
    }

    @Override
    @Transactional
    public void save(Material material) {
        entityManager.persist(new MaterialJpaEntity(material));
        entityManager.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<Material> findAll() {
        return repository.findAll(
                org.springframework.data.domain.Sort.by("code")
        ).stream()
                .map(MaterialJpaEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<Material> findByCodes(java.util.Set<String> codes) {
        if (codes.isEmpty()) {
            return java.util.List.of();
        }

        return repository.findAllById(codes).stream()
                .map(MaterialJpaEntity::toDomain)
                .toList();
    }
}
