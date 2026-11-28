package com.sirh.modules.humanresources.application.ports;

import com.sirh.modules.humanresources.domain.EmergencyContact;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmergencyContactRepository {

    Optional<EmergencyContact> findById(UUID id);

    List<EmergencyContact> findByEmployeeId(UUID employeeId);

    long countByEmployeeId(UUID employeeId);

    EmergencyContact save(EmergencyContact contact);

    void deleteById(UUID id);
}
