package com.sirh.modules.internallife.application.ports;

import com.sirh.modules.internallife.domain.StaffRepresentative;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffRepresentativeRepository {

    Optional<StaffRepresentative> findById(UUID id);

    List<StaffRepresentative> findAll();

    boolean existsByCompanyIdAndEmailIgnoreId(UUID companyId, String normalizedEmail, UUID excludeId);

    StaffRepresentative save(StaffRepresentative representative);

    void deleteById(UUID id);
}
