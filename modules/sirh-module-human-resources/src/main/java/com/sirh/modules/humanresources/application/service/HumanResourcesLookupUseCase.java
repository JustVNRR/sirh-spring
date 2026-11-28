package com.sirh.modules.humanresources.application.service;

import com.sirh.buildingblocks.application.ports.ContractTypeReferenceChecker;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.LocationReferenceChecker;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.domain.Position;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class HumanResourcesLookupUseCase
        implements HumanResourcesLookup, LocationReferenceChecker, ContractTypeReferenceChecker {

    private final EmployeeRepository employeeRepository;
    private final PositionRepository positionRepository;

    public HumanResourcesLookupUseCase(EmployeeRepository employeeRepository, PositionRepository positionRepository) {
        this.employeeRepository = employeeRepository;
        this.positionRepository = positionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EmployeeSummary> findEmployeeById(UUID employeeId) {
        if (employeeId == null) {
            return Optional.empty();
        }
        return employeeRepository
                .findById(employeeId)
                .map(e -> new EmployeeSummary(
                        e.getId(),
                        e.getUserId(),
                        e.getFirstName(),
                        e.getLastName(),
                        e.getProfessionalEmail(),
                        e.isActive()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EmployeeContractProfile> findEmployeeContractProfile(UUID employeeId) {
        if (employeeId == null) {
            return Optional.empty();
        }
        return employeeRepository
                .findById(employeeId)
                .map(e -> new EmployeeContractProfile(
                        e.getId(),
                        e.getCompanyId(),
                        e.getFirstName(),
                        e.getLastName(),
                        e.getProfessionalEmail(),
                        e.getPersonalEmail(),
                        e.getAddress(),
                        e.getBirthDate()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ActivePositionSummary> findActivePositionByEmployeeId(UUID employeeId) {
        if (employeeId == null) {
            return Optional.empty();
        }
        return positionRepository
                .findActiveByEmployeeIdOn(employeeId, LocalDate.now())
                .map(p -> new ActivePositionSummary(
                        p.getId(),
                        p.getCompanyId(),
                        p.getLocationId(),
                        p.getContractTypeId(),
                        p.getManagerId(),
                        p.getJobTitle(),
                        p.getDepartment(),
                        p.getStartAt(),
                        p.getEndAt()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PositionDetailSummary> findPositionById(UUID positionId) {
        if (positionId == null) {
            return Optional.empty();
        }
        return positionRepository
                .findById(positionId)
                .map(p -> new PositionDetailSummary(
                        p.getId(),
                        p.getEmployeeId(),
                        p.getCompanyId(),
                        p.getLocationId(),
                        p.getContractTypeId(),
                        p.getManagerId(),
                        p.getJobTitle(),
                        p.getDepartment(),
                        p.getStartAt(),
                        p.getEndAt(),
                        p.getAnnualGrossSalary()));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isDirectManagerOf(UUID managerEmployeeId, UUID subordinateEmployeeId) {
        if (managerEmployeeId == null || subordinateEmployeeId == null) {
            return false;
        }
        return positionRepository
                .findActiveByEmployeeIdOn(subordinateEmployeeId, LocalDate.now())
                .map(p -> managerEmployeeId.equals(p.getManagerId()))
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findDirectSubordinateIds(UUID managerEmployeeId) {
        if (managerEmployeeId == null) {
            return List.of();
        }
        Map<UUID, Position> latestActive = new HashMap<>();
        for (Position pos : positionRepository.findAllActiveOn(LocalDate.now())) {
            Position existing = latestActive.get(pos.getEmployeeId());
            if (existing == null || pos.getStartAt().isAfter(existing.getStartAt())) {
                latestActive.put(pos.getEmployeeId(), pos);
            }
        }
        List<UUID> subordinates = new ArrayList<>();
        for (Map.Entry<UUID, Position> entry : latestActive.entrySet()) {
            if (managerEmployeeId.equals(entry.getValue().getManagerId())) {
                subordinates.add(entry.getKey());
            }
        }
        return List.copyOf(subordinates);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isLocationReferenced(UUID locationId) {
        return locationId != null && positionRepository.existsByLocationId(locationId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isContractTypeReferenced(UUID contractTypeId) {
        return contractTypeId != null && positionRepository.existsByContractTypeId(contractTypeId);
    }
}
