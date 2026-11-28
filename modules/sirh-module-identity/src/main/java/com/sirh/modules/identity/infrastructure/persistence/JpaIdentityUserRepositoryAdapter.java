package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.application.ports.IdentityUserRepository;
import com.sirh.modules.identity.domain.IdentityUser;
import com.sirh.modules.identity.domain.RoleCode;
import com.sirh.modules.identity.infrastructure.persistence.entity.UserJpaEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class JpaIdentityUserRepositoryAdapter implements IdentityUserRepository {

    private final SpringDataUserRepository jpaRepository;

    public JpaIdentityUserRepositoryAdapter(SpringDataUserRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<IdentityUser> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<IdentityUser> findByEmployeeId(UUID employeeId) {
        return jpaRepository.findByEmployeeId(employeeId).map(this::toDomain);
    }

    @Override
    public Optional<IdentityUser> findByEmail(String normalizedEmail) {
        return jpaRepository.findByEmail(normalizedEmail).map(this::toDomain);
    }

    @Override
    public boolean existsByEmail(String normalizedEmail) {
        return jpaRepository.existsByEmail(normalizedEmail);
    }

    @Override
    public List<IdentityUser> findAllActive() {
        return jpaRepository.findByActiveTrue().stream().map(this::toDomain).toList();
    }

    @Override
    public IdentityUser save(IdentityUser user) {
        UserJpaEntity entity = jpaRepository.findById(user.getId()).orElseGet(UserJpaEntity::new);
        entity.setId(user.getId());
        entity.setEmployeeId(user.getEmployeeId());
        entity.setEmail(user.getEmail());
        entity.setPasswordHash(user.getPasswordHash());
        entity.setActive(user.isActive());
        entity.setFailedLoginAttempts(user.getFailedLoginAttempts());
        entity.setLockoutEndUtc(user.getLockoutEndUtc());
        entity.setRoleCodes(
                user.getRoles().stream().map(RoleCode::name).collect(Collectors.toCollection(HashSet::new)));
        return toDomain(jpaRepository.saveAndFlush(entity));
    }

    private IdentityUser toDomain(UserJpaEntity entity) {
        Set<RoleCode> roles = entity.getRoleCodes().stream()
                .map(code -> RoleCode.fromCode(code).orElse(RoleCode.UNKNOWN))
                .collect(Collectors.toSet());
        return new IdentityUser(
                entity.getId(),
                entity.getEmployeeId(),
                entity.getEmail(),
                entity.getPasswordHash(),
                entity.isActive(),
                entity.getFailedLoginAttempts(),
                entity.getLockoutEndUtc(),
                roles,
                entity.getCreatedAtUtc(),
                entity.getCreatedBy(),
                entity.getUpdatedAtUtc(),
                entity.getUpdatedBy(),
                entity.getVersion());
    }
}
