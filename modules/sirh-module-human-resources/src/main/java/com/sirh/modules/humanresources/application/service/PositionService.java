package com.sirh.modules.humanresources.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.application.ports.PositionReferenceChecker;
import com.sirh.buildingblocks.domain.SlugGenerator;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreatePositionRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.PositionResponse;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.UpdatePositionRequest;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.domain.HumanResourcesErrors;
import com.sirh.modules.humanresources.domain.Position;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class PositionService {

    private final PositionRepository positionRepository;
    private final EmployeeRepository employeeRepository;
    private final OrganizationLookup organizationLookup;
    private final List<PositionReferenceChecker> referenceCheckers;

    public PositionService(
            PositionRepository positionRepository,
            EmployeeRepository employeeRepository,
            OrganizationLookup organizationLookup,
            List<PositionReferenceChecker> referenceCheckers) {
        this.positionRepository = positionRepository;
        this.employeeRepository = employeeRepository;
        this.organizationLookup = organizationLookup;
        this.referenceCheckers = referenceCheckers == null ? List.of() : List.copyOf(referenceCheckers);
    }

    @Transactional(readOnly = true)
    public List<PositionResponse> listByEmployee(UUID employeeId, CurrentUser currentUser) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new DomainException(HumanResourcesErrors.employeeNotFound(employeeId));
        }

        boolean canReadAll = currentUser.hasPermission("positions:read:all");
        boolean isSelf =
                currentUser.employeeId() != null && currentUser.employeeId().equals(employeeId);
        boolean canReadSelf = isSelf && currentUser.hasPermission("positions:read:self");
        boolean isDirectManager = !canReadAll
                && !canReadSelf
                && currentUser.hasPermission("positions:read:team")
                && isDirectManagerOf(currentUser.employeeId(), employeeId);

        if (!canReadAll && !canReadSelf && !isDirectManager) {
            throw new DomainException(HumanResourcesErrors.accessDenied());
        }

        LocalDate today = LocalDate.now();
        return positionRepository.findByEmployeeIdOrderByStartAtDesc(employeeId).stream()
                .map(pos -> toResponse(pos, today))
                .toList();
    }

    @Transactional
    public PositionResponse create(CreatePositionRequest request) {
        if (!employeeRepository.existsById(request.employeeId())) {
            throw new DomainException(HumanResourcesErrors.employeeNotFound(request.employeeId()));
        }

        validatePositionReferences(
                request.employeeId(),
                request.companyId(),
                request.locationId(),
                request.contractTypeId(),
                request.managerId(),
                request.startAt(),
                request.endAt());

        String slug = generateUniqueSlug(request.jobTitle() + "-" + request.department());
        Position position = Position.create(
                null,
                request.employeeId(),
                request.companyId(),
                request.locationId(),
                request.contractTypeId(),
                request.managerId(),
                request.jobTitle(),
                request.department(),
                slug,
                request.startAt(),
                request.endAt(),
                request.annualGrossSalary());

        Position saved = positionRepository.save(position);
        return toResponse(saved, LocalDate.now());
    }

    @Transactional
    public PositionResponse update(UUID positionId, UpdatePositionRequest request) {
        Position position = positionRepository
                .findById(positionId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.positionNotFound(positionId)));

        if (!position.getRowVersion().equals(request.rowVersion())) {
            throw new DomainException(HumanResourcesErrors.concurrencyConflict("position"));
        }

        validatePositionReferences(
                position.getEmployeeId(),
                request.companyId(),
                request.locationId(),
                request.contractTypeId(),
                request.managerId(),
                request.startAt(),
                request.endAt());

        position.update(
                request.companyId(),
                request.locationId(),
                request.contractTypeId(),
                request.managerId(),
                request.jobTitle(),
                request.department(),
                request.startAt(),
                request.endAt(),
                request.annualGrossSalary());

        Position saved = positionRepository.save(position);
        return toResponse(saved, LocalDate.now());
    }

    @Transactional
    public void delete(UUID positionId) {
        if (positionRepository.findById(positionId).isEmpty()) {
            throw new DomainException(HumanResourcesErrors.positionNotFound(positionId));
        }

        for (PositionReferenceChecker checker : referenceCheckers) {
            if (checker.isPositionReferenced(positionId)) {
                throw new DomainException(HumanResourcesErrors.positionReferenced(positionId));
            }
        }

        positionRepository.deleteById(positionId);
    }

    private void validatePositionReferences(
            UUID employeeId,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            LocalDate startAt,
            LocalDate endAt) {
        if (endAt != null && endAt.isBefore(startAt)) {
            throw new DomainException(HumanResourcesErrors.invalidPositionDates());
        }
        if (managerId != null) {
            if (managerId.equals(employeeId)) {
                throw new DomainException(HumanResourcesErrors.selfManagerNotAllowed());
            }
            if (!employeeRepository.existsById(managerId)) {
                throw new DomainException(HumanResourcesErrors.managerNotFound(managerId));
            }
        }
        if (organizationLookup.findCompanyById(companyId).isEmpty()) {
            throw new DomainException(HumanResourcesErrors.companyNotFound(companyId));
        }
        OrganizationLookup.LocationSummary location = organizationLookup
                .findLocationById(locationId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.locationNotFound(locationId)));
        if (!companyId.equals(location.companyId())) {
            throw new DomainException(HumanResourcesErrors.locationCompanyMismatch());
        }
        if (organizationLookup.findContractTypeById(contractTypeId).isEmpty()) {
            throw new DomainException(HumanResourcesErrors.contractTypeNotFound(contractTypeId));
        }
    }

    private boolean isDirectManagerOf(UUID managerEmployeeId, UUID subordinateEmployeeId) {
        if (managerEmployeeId == null || subordinateEmployeeId == null) {
            return false;
        }
        return positionRepository
                .findActiveByEmployeeIdOn(subordinateEmployeeId, LocalDate.now())
                .map(pos -> managerEmployeeId.equals(pos.getManagerId()))
                .orElse(false);
    }

    private String generateUniqueSlug(String rawInput) {
        String base = SlugGenerator.toSlug(rawInput);
        if (base.isEmpty()) {
            base = "position";
        }
        String candidate = base;
        int suffix = 2;
        while (positionRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private static PositionResponse toResponse(Position pos, LocalDate today) {
        return new PositionResponse(
                pos.getId(),
                pos.getEmployeeId(),
                pos.getCompanyId(),
                pos.getLocationId(),
                pos.getContractTypeId(),
                pos.getManagerId(),
                pos.getJobTitle(),
                pos.getDepartment(),
                pos.getSlug(),
                pos.getStartAt(),
                pos.getEndAt(),
                pos.getAnnualGrossSalary(),
                pos.isActiveOn(today),
                pos.getRowVersion());
    }
}
