package com.sirh.buildingblocks.application.ports;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HumanResourcesLookup {

    Optional<EmployeeSummary> findEmployeeById(UUID employeeId);

    Optional<EmployeeContractProfile> findEmployeeContractProfile(UUID employeeId);

    Optional<ActivePositionSummary> findActivePositionByEmployeeId(UUID employeeId);

    Optional<PositionDetailSummary> findPositionById(UUID positionId);

    boolean isDirectManagerOf(UUID managerEmployeeId, UUID subordinateEmployeeId);

    List<UUID> findDirectSubordinateIds(UUID managerEmployeeId);

    record EmployeeSummary(
            UUID id,
            UUID userId,
            String firstName,
            String lastName,
            String professionalEmail,
            boolean active) {}

    record EmployeeContractProfile(
            UUID id,
            UUID companyId,
            String firstName,
            String lastName,
            String professionalEmail,
            String personalEmail,
            String address,
            LocalDate birthDate) {}

    record ActivePositionSummary(
            UUID positionId,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            LocalDate startAt,
            LocalDate endAt) {}

    record PositionDetailSummary(
            UUID positionId,
            UUID employeeId,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            LocalDate startAt,
            LocalDate endAt,
            BigDecimal annualGrossSalary) {}
}
