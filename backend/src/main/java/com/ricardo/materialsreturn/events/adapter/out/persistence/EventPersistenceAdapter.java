package com.ricardo.materialsreturn.events.adapter.out.persistence;

import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import jakarta.persistence.EntityManager;
import java.util.List;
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

    @Override
    @Transactional(readOnly = true)
    public List<CourseEvent> findAll(ReturnStatus status) {
        String hql = "select distinct e from CourseEventJpaEntity e " +
                "left join fetch e.items";

        if (status != null) {
            hql += " where e.returnStatus = :status";
        }

        hql += " order by e.number";

        var query = entityManager.createQuery(hql, CourseEventJpaEntity.class);

        if (status != null) {
            query.setParameter("status", status);
        }

        return query.getResultList().stream()
                .map(CourseEventJpaEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public boolean confirmReturnIfPending(String number) {
        int updated = entityManager.createQuery(
                "update CourseEventJpaEntity e " +
                "set e.returnStatus = :delivered " +
                "where e.number = :number and e.returnStatus = :pending"
        ).setParameter("delivered", ReturnStatus.ENTREGUE)
                .setParameter("pending", ReturnStatus.NAO_ENTREGUE)
                .setParameter("number", number)
                .executeUpdate();

        return updated == 1;
    }

    @Override
    @Transactional
    public boolean reopenReturnIfDelivered(String number) {
        int updated = entityManager.createQuery(
                "update CourseEventJpaEntity e " +
                "set e.returnStatus = :pending " +
                "where e.number = :number and e.returnStatus = :delivered"
        ).setParameter("pending", ReturnStatus.NAO_ENTREGUE)
                .setParameter("delivered", ReturnStatus.ENTREGUE)
                .setParameter("number", number)
                .executeUpdate();

        return updated == 1;
    }

    @Override
    @Transactional
    public boolean correctIfUnchanged(CourseEvent original, CourseEvent corrected) {
        CourseEventJpaEntity entity = entityManager.find(
                CourseEventJpaEntity.class,
                original.getNumber(),
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
        );

        if (entity == null) {
            return false;
        }

        CourseEvent current = entity.toDomain();

        if (!current.getCourseId().equals(original.getCourseId())
                || current.getReturnStatus() != original.getReturnStatus()
                || !quantitiesOf(current).equals(quantitiesOf(original))) {
            return false;
        }

        entity.applyCorrection(corrected);
        entityManager.flush();
        return true;
    }

    private java.util.Map<String, java.util.List<Integer>> quantitiesOf(
            CourseEvent event
    ) {
        return event.getItems().stream().collect(
                java.util.stream.Collectors.toMap(
                        item -> item.getMaterialCode(),
                        item -> java.util.List.of(
                                item.getReceivedQuantity(),
                                item.getDistributedQuantity()
                        )
                )
        );
    }
}
