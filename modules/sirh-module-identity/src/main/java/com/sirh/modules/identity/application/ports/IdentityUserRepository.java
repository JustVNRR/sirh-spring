package com.sirh.modules.identity.application.ports;

import com.sirh.modules.identity.domain.IdentityUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IdentityUserRepository {

    Optional<IdentityUser> findById(UUID id);

    Optional<IdentityUser> findByEmployeeId(UUID employeeId);

    Optional<IdentityUser> findByEmail(String normalizedEmail);

    boolean existsByEmail(String normalizedEmail);

    List<IdentityUser> findAllActive();

    IdentityUser save(IdentityUser user);
}
