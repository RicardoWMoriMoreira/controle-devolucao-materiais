package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class CoursePersistenceAdapter implements CourseRepository {

    private final EntityManager entityManager;

    public CoursePersistenceAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void save(Course course) {
        entityManager.persist(new CourseJpaEntity(course));
        entityManager.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Course> findAll() {
        return entityManager.createQuery(
                "select distinct c from CourseJpaEntity c " +
                "left join fetch c.materialCodes order by c.name, c.id",
                CourseJpaEntity.class
        ).getResultList().stream()
                .map(CourseJpaEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Course> findById(UUID id) {
        return Optional.ofNullable(
                entityManager.find(CourseJpaEntity.class, id)
        ).map(CourseJpaEntity::toDomain);
    }

    @Override
    @Transactional
    public boolean updateCompositionIfUnchanged(Course original, Course updated) {
        CourseJpaEntity entity = entityManager.find(
                CourseJpaEntity.class,
                original.getId(),
                LockModeType.PESSIMISTIC_WRITE
        );

        if (entity == null) {
            return false;
        }

        Course current = entity.toDomain();

        if (current.isActive() != original.isActive()
                || !new HashSet<>(current.getMaterialCodes()).equals(
                        new HashSet<>(original.getMaterialCodes())
                )) {
            return false;
        }

        entity.applyComposition(updated);
        entityManager.flush();
        return true;
    }

    @Override
    @Transactional
    public boolean deactivateIfActive(UUID id) {
        return entityManager.createQuery(
                "update CourseJpaEntity c set c.active = false " +
                "where c.id = :id and c.active = true"
        )
                .setParameter("id", id)
                .executeUpdate() == 1;
    }

    @Override
    @Transactional
    public boolean reactivateIfInactive(UUID id) {
        return entityManager.createQuery(
                "update CourseJpaEntity c set c.active = true " +
                "where c.id = :id and c.active = false"
        )
                .setParameter("id", id)
                .executeUpdate() == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Course> findByActive(boolean active) {
        return entityManager.createQuery(
                "select distinct c from CourseJpaEntity c " +
                "left join fetch c.materialCodes " +
                "where c.active = :active order by c.name, c.id",
                CourseJpaEntity.class
        )
                .setParameter("active", active)
                .getResultList().stream()
                .map(CourseJpaEntity::toDomain)
                .toList();
    }
}
