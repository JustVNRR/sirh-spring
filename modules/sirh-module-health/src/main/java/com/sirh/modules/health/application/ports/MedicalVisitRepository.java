package com.sirh.modules.health.application.ports;

import com.sirh.modules.health.domain.MedicalVisit;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedicalVisitRepository {

    Optional<MedicalVisit> findById(UUID id);

    List<MedicalVisit> findAll();

    List<MedicalVisit> findByEmployeeId(UUID employeeId);

    List<MedicalVisit> findUpcomingUnreminded(Instant fromUtc, Instant toUtc);

    List<MedicalVisit> findUpcomingOpenVisits(Instant fromUtc, Instant toUtc);

    MedicalVisit save(MedicalVisit visit);

    void deleteById(UUID id);
}
