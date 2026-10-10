package com.ricardo.materialsreturn.events.adapter.out.persistence;

import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class EventPersistenceAdapter implements EventRepository {

    private final EntityManager entityManager;

    public EventPersistenceAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByNumber(String number) {
        Long count = entityManager.createQuery(
                "select count(e) from CourseEventJpaEntity e where e.number = :number",
                Long.class
        ).setParameter("number", number)
                .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional
    public void save(CourseEvent event) {
        entityManager.persist(new CourseEventJpaEntity(event));
        entityManager.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CourseEvent> findByNumber(String number) {
        return Optional.ofNullable(
                entityManager.find(CourseEventJpaEntity.class, number)
        ).map(CourseEventJpaEntity::toDomain);
    }
}
