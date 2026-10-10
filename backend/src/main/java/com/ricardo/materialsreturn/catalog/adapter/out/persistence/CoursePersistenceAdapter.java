package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import jakarta.persistence.EntityManager;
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
        ).getResultList()
                .stream()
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
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
        );

        if (entity == null) {
            return false;
        }

        Course current = entity.toDomain();

        if (!new java.util.HashSet<>(current.getMaterialCodes()).equals(
                new java.util.HashSet<>(original.getMaterialCodes())
        )) {
            return false;
        }

        entity.applyComposition(updated);
        entityManager.flush();
        return true;
    }
}
