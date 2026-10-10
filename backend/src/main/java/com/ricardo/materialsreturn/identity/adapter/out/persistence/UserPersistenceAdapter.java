package com.ricardo.materialsreturn.identity.adapter.out.persistence;

import com.ricardo.materialsreturn.identity.application.port.out.UserRepository;
import com.ricardo.materialsreturn.identity.domain.AppUser;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class UserPersistenceAdapter implements UserRepository {

    private final EntityManager entityManager;

    public UserPersistenceAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AppUser> findByUsername(String username) {
        return entityManager.createQuery(
                "select u from AppUserJpaEntity u where u.username = :username",
                AppUserJpaEntity.class
        )
                .setParameter("username", username)
                .getResultStream()
                .findFirst()
                .map(AppUserJpaEntity::toDomain);
    }

    @Override
    @Transactional
    public void save(AppUser user) {
        entityManager.persist(new AppUserJpaEntity(user));
        entityManager.flush();
    }
}
