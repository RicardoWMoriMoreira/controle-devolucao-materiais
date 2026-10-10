package com.ricardo.materialsreturn.identity.application.port.out;

import com.ricardo.materialsreturn.identity.domain.AppUser;
import java.util.Optional;

public interface UserRepository {

    Optional<AppUser> findByUsername(String username);

    void save(AppUser user);
}
