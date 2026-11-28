package com.sirh.modules.identity.application.ports;

import com.sirh.modules.identity.domain.Permission;
import java.util.List;
import java.util.Set;

public interface PermissionRepository {

    List<Permission> findAllOrderByModuleAndCode();

    Set<String> findExistingCodes(Set<String> codes);
}
