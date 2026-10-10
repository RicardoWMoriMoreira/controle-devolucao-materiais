package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import jakarta.persistence.EntityManager;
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
}
