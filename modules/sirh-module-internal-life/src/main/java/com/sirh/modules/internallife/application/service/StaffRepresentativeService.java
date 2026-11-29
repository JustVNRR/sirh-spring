package com.sirh.modules.internallife.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.CreateStaffRepresentativeRequest;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.StaffRepresentativeResponse;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.UpdateStaffRepresentativeRequest;
import com.sirh.modules.internallife.application.ports.StaffRepresentativeRepository;
import com.sirh.modules.internallife.domain.InternalLifeErrors;
import com.sirh.modules.internallife.domain.StaffRepresentative;
import com.sirh.modules.internallife.domain.StaffRepresentativeRole;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class StaffRepresentativeService {

    private final StaffRepresentativeRepository repository;
    private final OrganizationLookup organizationLookup;
    private final HumanResourcesLookup humanResourcesLookup;

    public StaffRepresentativeService(
            StaffRepresentativeRepository repository,
            OrganizationLookup organizationLookup,
            HumanResourcesLookup humanResourcesLookup) {
        this.repository = repository;
        this.organizationLookup = organizationLookup;
        this.humanResourcesLookup = humanResourcesLookup;
    }

    @Transactional(readOnly = true)
    public PagedResult<StaffRepresentativeResponse> list(
            UUID companyId,
            StaffRepresentativeRole role,
            Boolean harassmentAdvisor,
            String search,
            PagedRequest pageRequest) {
        String q = (search == null || search.isBlank()) ? null : search.trim().toLowerCase(Locale.ROOT);
        List<StaffRepresentativeResponse> items = repository.findAll().stream()
                .filter(r -> companyId == null || companyId.equals(r.getCompanyId()))
                .filter(r -> role == null || role == r.getRole())
                .filter(r -> harassmentAdvisor == null || r.isHarassmentAdvisor() == harassmentAdvisor)
                .filter(r -> q == null || matchesSearch(r, q))
                .sorted(Comparator.comparing(StaffRepresentative::getLastName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(StaffRepresentative::getFirstName, String.CASE_INSENSITIVE_ORDER))
                .map(StaffRepresentativeService::toResponse)
                .toList();
        int total = items.size();
        int from = Math.min((pageRequest.page() - 1) * pageRequest.pageSize(), total);
        int to = Math.min(from + pageRequest.pageSize(), total);
        return PagedResult.of(items.subList(from, to), pageRequest.page(), pageRequest.pageSize(), total);
    }

    @Transactional(readOnly = true)
    public StaffRepresentativeResponse getById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public StaffRepresentativeResponse create(CreateStaffRepresentativeRequest req) {
        validateReferencesAndDates(req.companyId(), req.employeeId(), req.mandateStartDate(), req.mandateEndDate());
        String normalizedEmail = StaffRepresentative.normalizeEmail(req.email());
        if (repository.existsByCompanyIdAndEmailIgnoreId(req.companyId(), normalizedEmail, null)) {
            throw new DomainException(InternalLifeErrors.staffRepresentativeDuplicateEmail());
        }
        StaffRepresentative entity = StaffRepresentative.create(
                req.companyId(),
                req.employeeId(),
                req.firstName(),
                req.lastName(),
                normalizedEmail,
                req.phone(),
                req.role(),
                req.harassmentAdvisor(),
                req.mandateStartDate(),
                req.mandateEndDate(),
                req.notes());
        return toResponse(repository.save(entity));
    }

    @Transactional
    public StaffRepresentativeResponse update(UUID id, UpdateStaffRepresentativeRequest req) {
        StaffRepresentative entity = findOrThrow(id);
        if (entity.getVersion() != req.rowVersion()) {
            throw new DomainException(InternalLifeErrors.versionConflict());
        }
        validateReferencesAndDates(req.companyId(), req.employeeId(), req.mandateStartDate(), req.mandateEndDate());
        String normalizedEmail = StaffRepresentative.normalizeEmail(req.email());
        if (repository.existsByCompanyIdAndEmailIgnoreId(req.companyId(), normalizedEmail, id)) {
            throw new DomainException(InternalLifeErrors.staffRepresentativeDuplicateEmail());
        }
        entity.update(
                req.companyId(),
                req.employeeId(),
                req.firstName(),
                req.lastName(),
                normalizedEmail,
                req.phone(),
                req.role(),
                req.harassmentAdvisor(),
                req.mandateStartDate(),
                req.mandateEndDate(),
                req.notes());
        return toResponse(repository.save(entity));
    }

    @Transactional
    public void delete(UUID id) {
        findOrThrow(id);
        repository.deleteById(id);
    }

    private StaffRepresentative findOrThrow(UUID id) {
        return repository
                .findById(id)
                .orElseThrow(() -> new DomainException(InternalLifeErrors.staffRepresentativeNotFound()));
    }

    private void validateReferencesAndDates(UUID companyId, UUID employeeId, LocalDate startDate, LocalDate endDate) {
        if (organizationLookup.findCompanyById(companyId).isEmpty()) {
            throw new DomainException(InternalLifeErrors.companyNotFound());
        }
        if (employeeId != null
                && humanResourcesLookup.findEmployeeById(employeeId).isEmpty()) {
            throw new DomainException(InternalLifeErrors.employeeNotFound());
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new DomainException(InternalLifeErrors.invalidMandateDates());
        }
    }

    private static boolean matchesSearch(StaffRepresentative r, String q) {
        return r.getFirstName().toLowerCase(Locale.ROOT).contains(q)
                || r.getLastName().toLowerCase(Locale.ROOT).contains(q)
                || r.getEmail().toLowerCase(Locale.ROOT).contains(q);
    }

    private static StaffRepresentativeResponse toResponse(StaffRepresentative r) {
        return new StaffRepresentativeResponse(
                r.getId(),
                r.getCompanyId(),
                r.getEmployeeId(),
                r.getFirstName(),
                r.getLastName(),
                r.getEmail(),
                r.getPhone(),
                r.getRole(),
                r.isHarassmentAdvisor(),
                r.getMandateStartDate(),
                r.getMandateEndDate(),
                r.getNotes(),
                r.getCreatedAtUtc(),
                r.getUpdatedAtUtc(),
                r.getVersion());
    }
}
