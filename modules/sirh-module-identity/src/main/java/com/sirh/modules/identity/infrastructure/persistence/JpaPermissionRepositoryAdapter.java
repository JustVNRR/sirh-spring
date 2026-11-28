package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.application.ports.PermissionRepository;
import com.sirh.modules.identity.domain.Permission;
import java.util.List;
import java.util.Set;

public class JpaPermissionRepositoryAdapter implements PermissionRepository {

    private final SpringDataPermissionRepository jpaRepository;

    public JpaPermissionRepositoryAdapter(SpringDataPermissionRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Permission> findAllOrderByModuleAndCode() {
        return jpaRepository.findAllByOrderByModuleAscCodeAsc().stream()
                .map(e -> new Permission(e.getId(), e.getCode(), e.getModule(), e.getDescription()))
                .toList();
    }

    @Override
    public Set<String> findExistingCodes(Set<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Set.of();
        }
        return jpaRepository.findExistingCodes(codes);
    }
}
