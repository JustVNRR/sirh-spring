package com.sirh.buildingblocks.application;

import java.util.Optional;

public interface CurrentUserProvider {

    Optional<CurrentUser> getCurrentUser();

    default CurrentUser requireCurrentUser() {
        return getCurrentUser()
                .orElseThrow(() -> new DomainException(
                        com.sirh.buildingblocks.domain.DomainError.unauthorized(
                                "auth.unauthenticated", "Authentication is required to access this resource.")));
    }
}
