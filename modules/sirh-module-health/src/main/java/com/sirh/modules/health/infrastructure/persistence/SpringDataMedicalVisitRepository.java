package com.sirh.modules.health.infrastructure.persistence;

import com.sirh.modules.health.infrastructure.persistence.entity.MedicalVisitJpaEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataMedicalVisitRepository extends JpaRepository<MedicalVisitJpaEntity, UUID> {

    List<MedicalVisitJpaEntity> findByEmployeeId(UUID employeeId);

    @Query(
            """
            SELECT v FROM MedicalVisitJpaEntity v
            WHERE v.carriedOut = false
              AND v.reminderSentAtUtc IS NULL
              AND v.scheduledAtUtc >= :fromUtc
              AND v.scheduledAtUtc < :toUtc
            """)
    List<MedicalVisitJpaEntity> findUpcomingUnreminded(
            @Param("fromUtc") Instant fromUtc, @Param("toUtc") Instant toUtc);

    @Query(
            """
            SELECT v FROM MedicalVisitJpaEntity v
            WHERE v.carriedOut = false
              AND v.scheduledAtUtc >= :fromUtc
              AND v.scheduledAtUtc <= :toUtc
            """)
    List<MedicalVisitJpaEntity> findUpcomingOpenVisits(
            @Param("fromUtc") Instant fromUtc, @Param("toUtc") Instant toUtc);
}
