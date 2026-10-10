package com.ricardo.materialsreturn.identity.adapter.out.persistence;

import com.ricardo.materialsreturn.identity.domain.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "app_users")
public class AppUserJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, columnDefinition = "TEXT")
    private String passwordHash;

    @Column(nullable = false)
    private boolean active;

    protected AppUserJpaEntity() {
    }

    public AppUserJpaEntity(AppUser user) {
        this.id = user.id();
        this.name = user.name();
        this.username = user.username();
        this.passwordHash = user.passwordHash();
        this.active = user.active();
    }

    public AppUser toDomain() {
        return new AppUser(id, name, username, passwordHash, active);
    }
}
