package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.application.ports.RoleRepository;
import com.sirh.modules.identity.domain.Role;
import com.sirh.modules.identity.domain.RoleCode;
import com.sirh.modules.identity.infrastructure.persistence.entity.RoleJpaEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class JpaRoleRepositoryAdapter implements RoleRepository {

    private final SpringDataRoleRepository jpaRepository;

    public JpaRoleRepositoryAdapter(SpringDataRoleRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Role> findAllOrderByPriorityAsc() {
        return jpaRepository.findAllByOrderByPriorityAsc().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<Role> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Role> findByCode(RoleCode code) {
        return jpaRepository.findByCode(code.name()).map(this::toDomain);
    }

    @Override
    public List<Role> findByCodes(Set<RoleCode> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        Set<String> names = codes.stream().map(RoleCode::name).collect(Collectors.toSet());
        return jpaRepository.findByCodeIn(names).stream().map(this::toDomain).toList();
    }

    @Override
    public Role save(Role role) {
        RoleJpaEntity entity = jpaRepository.findById(role.getId()).orElseGet(RoleJpaEntity::new);
        entity.setId(role.getId());
        entity.setCode(role.getCode().name());
        entity.setLabel(role.getLabel());
        entity.setPriority(role.getPriority());
        entity.setPermissionCodes(new HashSet<>(role.getPermissionCodes()));
        return toDomain(jpaRepository.save(entity));
    }

    private Role toDomain(RoleJpaEntity entity) {
        RoleCode code = RoleCode.fromCode(entity.getCode()).orElse(RoleCode.UNKNOWN);
        return new Role(entity.getId(), code, entity.getLabel(), entity.getPriority(), entity.getPermissionCodes());
    }
}
