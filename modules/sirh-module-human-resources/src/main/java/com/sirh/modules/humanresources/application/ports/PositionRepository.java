package com.sirh.modules.humanresources.application.ports;

import com.sirh.modules.humanresources.domain.Position;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PositionRepository {

    Optional<Position> findById(UUID id);

    List<Position> findByEmployeeIdOrderByStartAtDesc(UUID employeeId);

    List<Position> findAllActiveOn(LocalDate referenceDate);

    Optional<Position> findActiveByEmployeeIdOn(UUID employeeId, LocalDate referenceDate);

    boolean existsBySlug(String slug);

    boolean existsByLocationId(UUID locationId);

    boolean existsByContractTypeId(UUID contractTypeId);

    Position save(Position position);

    void deleteById(UUID id);
}
