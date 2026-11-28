package com.sirh.modules.identity.application.ports;

import com.sirh.modules.identity.domain.Role;
import com.sirh.modules.identity.domain.RoleCode;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface RoleRepository {

    List<Role> findAllOrderByPriorityAsc();

    Optional<Role> findById(UUID id);

    Optional<Role> findByCode(RoleCode code);

    List<Role> findByCodes(Set<RoleCode> codes);

    Role save(Role role);
}
