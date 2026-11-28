package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.infrastructure.persistence.entity.StaffRepresentativeJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataStaffRepresentativeRepository extends JpaRepository<StaffRepresentativeJpaEntity, UUID> {

    boolean existsByCompanyIdAndEmail(UUID companyId, String email);

    boolean existsByCompanyIdAndEmailAndIdNot(UUID companyId, String email, UUID excludeId);
}
