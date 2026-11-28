package com.sirh.modules.organization.infrastructure.persistence;

import com.sirh.modules.organization.infrastructure.persistence.entity.ContractTypeJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataContractTypeRepository extends JpaRepository<ContractTypeJpaEntity, UUID> {

    @Query("select ct from ContractTypeJpaEntity ct "
            + "where (:active is null or ct.active = :active) "
            + "and (:search is null or lower(ct.code) like lower(concat('%', :search, '%')) "
            + "or lower(ct.label) like lower(concat('%', :search, '%'))) "
            + "order by ct.system desc, ct.code asc")
    Page<ContractTypeJpaEntity> search(
            @Param("search") String search, @Param("active") Boolean active, Pageable pageable);

    Optional<ContractTypeJpaEntity> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, UUID id);
}
