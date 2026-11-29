package com.sirh.modules.humanresources.infrastructure.persistence;

import com.sirh.modules.humanresources.infrastructure.persistence.entity.PositionJpaEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataPositionRepository extends JpaRepository<PositionJpaEntity, UUID> {

    List<PositionJpaEntity> findByEmployeeIdOrderByStartAtDesc(UUID employeeId);

    @Query(
            """
            SELECT p FROM PositionJpaEntity p
            WHERE p.startAt <= :refDate
              AND (p.endAt IS NULL OR p.endAt >= :refDate)
            ORDER BY p.startAt DESC
            """)
    List<PositionJpaEntity> findAllActiveOn(@Param("refDate") LocalDate refDate);

    @Query(
            """
            SELECT p FROM PositionJpaEntity p
            WHERE p.employeeId = :employeeId
              AND p.startAt <= :refDate
              AND (p.endAt IS NULL OR p.endAt >= :refDate)
            ORDER BY p.startAt DESC
            """)
    List<PositionJpaEntity> findActiveByEmployeeIdOn(
            @Param("employeeId") UUID employeeId, @Param("refDate") LocalDate refDate);

    boolean existsBySlug(String slug);

    boolean existsByLocationId(UUID locationId);

    boolean existsByContractTypeId(UUID contractTypeId);
}
