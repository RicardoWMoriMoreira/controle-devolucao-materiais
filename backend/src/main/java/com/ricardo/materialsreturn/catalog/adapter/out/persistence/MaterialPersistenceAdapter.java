package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Sort;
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
    public List<Material> findAll() {
        return repository.findAll(Sort.by("code")).stream()
                .map(MaterialJpaEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Material> findByCodes(Set<String> codes) {
        if (codes.isEmpty()) {
            return List.of();
        }

        return repository.findAllById(codes).stream()
                .map(MaterialJpaEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Material> findByCode(String code) {
        return repository.findById(code)
                .map(MaterialJpaEntity::toDomain);
    }

    @Override
    @Transactional
    public boolean deactivateIfActive(String code) {
        return entityManager.createQuery(
                "update MaterialJpaEntity m set m.active = false " +
                "where m.code = :code and m.active = true"
        )
                .setParameter("code", code)
                .executeUpdate() == 1;
    }

    @Override
    @Transactional
    public boolean reactivateIfInactive(String code) {
        return entityManager.createQuery(
                "update MaterialJpaEntity m set m.active = true " +
                "where m.code = :code and m.active = false"
        )
                .setParameter("code", code)
                .executeUpdate() == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Material> findByActive(boolean active) {
        return entityManager.createQuery(
                "select m from MaterialJpaEntity m " +
                "where m.active = :active order by m.code",
                MaterialJpaEntity.class
        )
                .setParameter("active", active)
                .getResultList().stream()
                .map(MaterialJpaEntity::toDomain)
                .toList();
    }
}
