package com.sirh.modules.humanresources.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.domain.SlugGenerator;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.ActivePositionSummaryDto;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreateEmployeeRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.EmployeeDetailResponse;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.EmployeeListItemResponse;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.UpdateEmployeeRequest;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.domain.Employee;
import com.sirh.modules.humanresources.domain.HumanResourcesErrors;
import com.sirh.modules.humanresources.domain.Position;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final PositionRepository positionRepository;
    private final OrganizationLookup organizationLookup;
    private final IdentityUserProvisioningService identityProvisioning;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            PositionRepository positionRepository,
            OrganizationLookup organizationLookup,
            IdentityUserProvisioningService identityProvisioning) {
        this.employeeRepository = employeeRepository;
        this.positionRepository = positionRepository;
        this.organizationLookup = organizationLookup;
        this.identityProvisioning = identityProvisioning;
    }

    @Transactional(readOnly = true)
    public PagedResult<EmployeeListItemResponse> list(
            UUID companyId,
            String job,
            UUID managerId,
            String department,
            Boolean active,
            Boolean inPosition,
            String role,
            String search,
            PagedRequest pagedRequest,
            CurrentUser currentUser) {
        boolean canReadAll = currentUser.hasPermission("employees:read:all");
        boolean canReadTeam = currentUser.hasPermission("employees:read:team");
        if (!canReadAll && !canReadTeam) {
            throw new DomainException(HumanResourcesErrors.accessDenied());
        }

        LocalDate today = LocalDate.now();
        Map<UUID, Position> activePositionsByEmployee = indexActivePositions(today);

        Set<UUID> allowedSubordinates = null;
        if (!canReadAll) {
            allowedSubordinates = new HashSet<>();
            UUID actorEmployeeId = currentUser.employeeId();
            if (actorEmployeeId != null) {
                for (Map.Entry<UUID, Position> entry : activePositionsByEmployee.entrySet()) {
                    if (actorEmployeeId.equals(entry.getValue().getManagerId())) {
                        allowedSubordinates.add(entry.getKey());
                    }
                }
            }
        }

        String jobFilter = normalizeLower(job);
        String deptFilter = normalizeLower(department);
        String roleFilter = role == null || role.isBlank() ? null : role.trim().toUpperCase(Locale.ROOT);
        String searchFilter = normalizeLower(search);

        List<Employee> allEmployees = employeeRepository.findAll();
        Set<UUID> teamScope = allowedSubordinates;

        List<EmployeeListItemResponse> filtered = allEmployees.stream()
                .filter(e -> teamScope == null || teamScope.contains(e.getId()))
                .filter(e -> companyId == null || companyId.equals(e.getCompanyId()))
                .filter(e -> active == null || e.isActive() == active)
                .filter(e -> matchesSearch(e, searchFilter))
                .filter(e -> matchesPositionFilters(
                        activePositionsByEmployee.get(e.getId()), jobFilter, managerId, deptFilter, inPosition))
                .map(e -> {
                    Set<String> roles = identityProvisioning.getRoleCodesByUserId(e.getUserId());
                    Position pos = activePositionsByEmployee.get(e.getId());
                    return toListItem(e, roles, pos);
                })
                .filter(item -> roleFilter == null || item.roles().contains(roleFilter))
                .sorted(Comparator.comparing(EmployeeListItemResponse::lastName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(EmployeeListItemResponse::firstName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        int total = filtered.size();
        int fromIndex = Math.min(pagedRequest.zeroBasedPage() * pagedRequest.pageSize(), total);
        int toIndex = Math.min(fromIndex + pagedRequest.pageSize(), total);
        return PagedResult.of(filtered.subList(fromIndex, toIndex), pagedRequest.page(), pagedRequest.pageSize(), total);
    }

    @Transactional(readOnly = true)
    public EmployeeDetailResponse getById(UUID employeeId, CurrentUser currentUser) {
        Employee employee = employeeRepository
                .findById(employeeId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.employeeNotFound(employeeId)));

        boolean isSelf = currentUser.employeeId() != null && currentUser.employeeId().equals(employeeId);
        boolean canReadAll = currentUser.hasPermission("employees:read:all");
        boolean canReadSelf = isSelf && currentUser.hasPermission("employees:read:self");
        boolean isDirectManager = !canReadAll
                && !canReadSelf
                && currentUser.hasPermission("employees:read:team")
                && isDirectManagerOf(currentUser.employeeId(), employeeId);

        if (!canReadAll && !canReadSelf && !isDirectManager) {
            throw new DomainException(HumanResourcesErrors.accessDenied());
        }

        boolean includeSensitivePii = canReadAll || canReadSelf;
        Set<String> roles = identityProvisioning.getRoleCodesByUserId(employee.getUserId());
        Position activePosition =
                positionRepository.findActiveByEmployeeIdOn(employeeId, LocalDate.now()).orElse(null);

        return toDetailResponse(employee, roles, activePosition, includeSensitivePii);
    }

    @Transactional
    public EmployeeDetailResponse create(CreateEmployeeRequest request, CurrentUser currentUser) {
        OrganizationLookup.CompanySummary company = organizationLookup
                .findCompanyById(request.companyId())
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.companyNotFound(request.companyId())));

        UUID newEmployeeId = UuidV7Generator.nextId();
        String slug = generateUniqueSlug(request.firstName() + "-" + request.lastName());
        String professionalEmail =
                generateUniqueProfessionalEmail(request.firstName(), request.lastName(), company.slug());

        IdentityUserProvisioningService.ProvisionedUser provisioned = identityProvisioning.createUserAccount(
                newEmployeeId,
                professionalEmail,
                request.initialPassword(),
                request.roles(),
                currentUser.roles());

        Employee employee = Employee.create(
                newEmployeeId,
                provisioned.userId(),
                company.id(),
                request.firstName(),
                request.lastName(),
                slug,
                professionalEmail,
                request.personalEmail(),
                request.personalPhone(),
                request.address(),
                request.birthDate(),
                request.nationalId());

        Employee saved = employeeRepository.save(employee);
        return toDetailResponse(saved, provisioned.roles(), null, true);
    }

    @Transactional
    public EmployeeDetailResponse update(UUID employeeId, UpdateEmployeeRequest request, CurrentUser currentUser) {
        Employee employee = employeeRepository
                .findById(employeeId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.employeeNotFound(employeeId)));

        if (!employee.getRowVersion().equals(request.rowVersion())) {
            throw new DomainException(HumanResourcesErrors.concurrencyConflict("employee"));
        }

        if (organizationLookup.findCompanyById(request.companyId()).isEmpty()) {
            throw new DomainException(HumanResourcesErrors.companyNotFound(request.companyId()));
        }

        identityProvisioning.updateUserRoles(employee.getUserId(), request.roles(), currentUser.roles());

        employee.updateProfile(
                request.companyId(),
                request.firstName(),
                request.lastName(),
                request.personalEmail(),
                request.personalPhone(),
                request.address(),
                request.birthDate(),
                request.nationalId());

        Employee saved = employeeRepository.save(employee);
        Set<String> updatedRoles = identityProvisioning.getRoleCodesByUserId(saved.getUserId());
        Position activePosition =
                positionRepository.findActiveByEmployeeIdOn(employeeId, LocalDate.now()).orElse(null);

        return toDetailResponse(saved, updatedRoles, activePosition, true);
    }

    @Transactional
    public void deactivate(UUID employeeId, CurrentUser currentUser) {
        Employee employee = employeeRepository
                .findById(employeeId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.employeeNotFound(employeeId)));

        identityProvisioning.deactivateUserAndRevokeSessions(employee.getUserId(), currentUser.roles());
        employee.deactivate();
        employeeRepository.save(employee);
    }

    @Transactional
    public void activate(UUID employeeId, CurrentUser currentUser) {
        Employee employee = employeeRepository
                .findById(employeeId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.employeeNotFound(employeeId)));

        identityProvisioning.activateUser(employee.getUserId(), currentUser.roles());
        employee.activate();
        employeeRepository.save(employee);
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

    private Map<UUID, Position> indexActivePositions(LocalDate today) {
        Map<UUID, Position> result = new HashMap<>();
        for (Position pos : positionRepository.findAllActiveOn(today)) {
            Position existing = result.get(pos.getEmployeeId());
            if (existing == null || pos.getStartAt().isAfter(existing.getStartAt())) {
                result.put(pos.getEmployeeId(), pos);
            }
        }
        return result;
    }

    private boolean matchesSearch(Employee employee, String searchFilter) {
        if (searchFilter == null) {
            return true;
        }
        String fullName = (employee.getFirstName() + " " + employee.getLastName()).toLowerCase(Locale.ROOT);
        return fullName.contains(searchFilter)
                || employee.getProfessionalEmail().toLowerCase(Locale.ROOT).contains(searchFilter)
                || employee.getSlug().toLowerCase(Locale.ROOT).contains(searchFilter);
    }

    private boolean matchesPositionFilters(
            Position activePos,
            String jobFilter,
            UUID managerId,
            String deptFilter,
            Boolean inPosition) {
        if (inPosition != null) {
            boolean hasPosition = activePos != null;
            if (hasPosition != inPosition) {
                return false;
            }
        }
        if (jobFilter != null
                && (activePos == null
                        || !activePos.getJobTitle().toLowerCase(Locale.ROOT).contains(jobFilter))) {
            return false;
        }
        if (managerId != null && (activePos == null || !managerId.equals(activePos.getManagerId()))) {
            return false;
        }
        if (deptFilter != null
                && (activePos == null
                        || !activePos.getDepartment().toLowerCase(Locale.ROOT).equals(deptFilter))) {
            return false;
        }
        return true;
    }

    private String generateUniqueSlug(String rawInput) {
        String base = SlugGenerator.toSlug(rawInput);
        if (base.isEmpty()) {
            base = "employee";
        }
        String candidate = base;
        int suffix = 2;
        while (employeeRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private String generateUniqueProfessionalEmail(String firstName, String lastName, String companySlug) {
        int suffix = 1;
        while (true) {
            String candidate = Employee.buildProfessionalEmail(firstName, lastName, companySlug, suffix);
            if (!employeeRepository.existsByProfessionalEmailIgnoreCase(candidate)
                    && !identityProvisioning.emailExists(candidate)) {
                return candidate;
            }
            suffix++;
        }
    }

    private static EmployeeListItemResponse toListItem(Employee e, Set<String> roles, Position activePos) {
        return new EmployeeListItemResponse(
                e.getId(),
                e.getUserId(),
                e.getCompanyId(),
                e.getFirstName(),
                e.getLastName(),
                e.getSlug(),
                e.getProfessionalEmail(),
                e.isActive(),
                roles,
                toActivePositionDto(activePos),
                e.getRowVersion());
    }

    private static EmployeeDetailResponse toDetailResponse(
            Employee e, Set<String> roles, Position activePos, boolean includeSensitivePii) {
        return new EmployeeDetailResponse(
                e.getId(),
                e.getUserId(),
                e.getCompanyId(),
                e.getFirstName(),
                e.getLastName(),
                e.getSlug(),
                e.getProfessionalEmail(),
                includeSensitivePii ? e.getPersonalEmail() : null,
                includeSensitivePii ? e.getPersonalPhone() : null,
                includeSensitivePii ? e.getAddress() : null,
                e.getBirthDate(),
                includeSensitivePii ? e.getNationalId() : null,
                e.isActive(),
                roles,
                toActivePositionDto(activePos),
                e.getCreatedAtUtc(),
                e.getUpdatedAtUtc(),
                e.getRowVersion());
    }

    private static ActivePositionSummaryDto toActivePositionDto(Position pos) {
        if (pos == null) {
            return null;
        }
        return new ActivePositionSummaryDto(
                pos.getId(),
                pos.getCompanyId(),
                pos.getLocationId(),
                pos.getContractTypeId(),
                pos.getManagerId(),
                pos.getJobTitle(),
                pos.getDepartment(),
                pos.getStartAt(),
                pos.getEndAt());
    }

    private static String normalizeLower(String value) {
        return (value == null || value.isBlank()) ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}
