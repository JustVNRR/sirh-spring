package com.sirh.buildingblocks.application.ports;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface IdentityUserProvisioningService {

    ProvisionedUser createUserAccount(
            UUID employeeId, String email, String rawPassword, Set<String> roleCodes, Set<String> actorRoles);

    void updateUserRoles(UUID userId, Set<String> roleCodes, Set<String> actorRoles);

    void deactivateUserAndRevokeSessions(UUID userId, Set<String> actorRoles);

    void activateUser(UUID userId, Set<String> actorRoles);

    boolean emailExists(String email);

    Optional<UUID> findUserIdByEmployeeId(UUID employeeId);

    Set<String> getRoleCodesByUserId(UUID userId);

    List<UserRecipient> findActiveRecipientsByRoleCodes(Set<String> roleCodes);

    List<String> resolveRoleCodes(Collection<String> rawRoleCodes);

    record ProvisionedUser(UUID userId, String email, Set<String> roles) {}

    record UserRecipient(UUID userId, UUID employeeId, String email) {}
}
