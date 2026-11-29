package com.sirh.modules.humanresources.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.CreateEmployeeDocumentCommand;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.DownloadedDocument;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.EmployeeDocumentResponse;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.ResidentPermitDetailsResponse;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.RqthDetailsResponse;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.UpdateEmployeeDocumentCommand;
import com.sirh.modules.humanresources.application.ports.EmployeeDocumentRepository;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.domain.EmployeeDocument;
import com.sirh.modules.humanresources.domain.EmployeeDocument.ResidentPermitDetails;
import com.sirh.modules.humanresources.domain.EmployeeDocument.RqthCertificateDetails;
import com.sirh.modules.humanresources.domain.EmployeeDocumentCategory;
import com.sirh.modules.humanresources.domain.EmployeeDocumentType;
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

public class EmployeeDocumentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp");

    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;
    private final PositionRepository positionRepository;
    private final FileStorageService fileStorageService;
    private final FileValidator fileValidator;

    public EmployeeDocumentService(
            EmployeeDocumentRepository documentRepository,
            EmployeeRepository employeeRepository,
            PositionRepository positionRepository,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        this.documentRepository = documentRepository;
        this.employeeRepository = employeeRepository;
        this.positionRepository = positionRepository;
        this.fileStorageService = fileStorageService;
        this.fileValidator = fileValidator;
    }

    @Transactional(readOnly = true)
    public PagedResult<EmployeeDocumentResponse> list(
            UUID employeeId,
            String categoryFilter,
            List<String> documentTypeFilters,
            String search,
            PagedRequest pagedRequest,
            CurrentUser currentUser) {
        boolean canReadAll = currentUser.hasPermission("employee-docs:read:all");
        boolean canReadTeam = currentUser.hasPermission("employee-docs:read:team");
        boolean canReadSelf = currentUser.hasPermission("employee-docs:read:self");
        if (!canReadAll && !canReadTeam && !canReadSelf) {
            throw new DomainException(HumanResourcesErrors.accessDenied());
        }

        EmployeeDocumentCategory parsedCategory = parseOptionalCategory(categoryFilter);
        Set<EmployeeDocumentType> parsedTypes = parseOptionalTypes(documentTypeFilters);
        String searchLower =
                (search == null || search.isBlank()) ? null : search.trim().toLowerCase(Locale.ROOT);

        Set<UUID> subordinates =
                canReadTeam && !canReadAll ? findDirectSubordinates(currentUser.employeeId()) : Set.of();

        List<EmployeeDocumentResponse> filtered = documentRepository.findAll().stream()
                .filter(doc -> canUserReadDocument(doc, currentUser, subordinates))
                .filter(doc -> employeeId == null || employeeId.equals(doc.getEmployeeId()))
                .filter(doc -> parsedCategory == null || parsedCategory == doc.getCategory())
                .filter(doc -> parsedTypes.isEmpty() || parsedTypes.contains(doc.getDocumentType()))
                .filter(doc -> matchesSearch(doc, searchLower))
                .sorted(Comparator.comparing(
                        EmployeeDocument::getCreatedAtUtc, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(EmployeeDocumentService::toResponse)
                .toList();

        int total = filtered.size();
        int fromIndex = Math.min(pagedRequest.zeroBasedPage() * pagedRequest.pageSize(), total);
        int toIndex = Math.min(fromIndex + pagedRequest.pageSize(), total);
        return PagedResult.of(
                filtered.subList(fromIndex, toIndex), pagedRequest.page(), pagedRequest.pageSize(), total);
    }

    @Transactional(readOnly = true)
    public EmployeeDocumentResponse getById(UUID documentId, CurrentUser currentUser) {
        EmployeeDocument doc = findAndAuthorizeRead(documentId, currentUser);
        return toResponse(doc);
    }

    @Transactional(readOnly = true)
    public DownloadedDocument downloadFile(UUID documentId, CurrentUser currentUser) {
        EmployeeDocument doc = findAndAuthorizeRead(documentId, currentUser);
        byte[] content = fileStorageService.retrieve(StorageScope.EMPLOYEE_SENSITIVE, doc.getStorageKey());
        return new DownloadedDocument(doc.getOriginalFileName(), doc.getContentType(), content);
    }

    @Transactional
    public EmployeeDocumentResponse create(CreateEmployeeDocumentCommand cmd, CurrentUser currentUser) {
        if (cmd.employeeId() == null) {
            throw new DomainException(HumanResourcesErrors.invalidDocumentPayload("employeeId is required."));
        }
        if (!employeeRepository.existsById(cmd.employeeId())) {
            throw new DomainException(HumanResourcesErrors.employeeNotFound(cmd.employeeId()));
        }

        EmployeeDocumentCategory category = parseRequiredCategory(cmd.category());
        EmployeeDocumentType docType = parseRequiredType(cmd.documentType());
        enforceWriteAccess(cmd.employeeId(), category, currentUser);

        if (cmd.title() == null || cmd.title().isBlank()) {
            throw new DomainException(HumanResourcesErrors.invalidDocumentPayload("title is required."));
        }
        if (cmd.fileBytes() == null || cmd.fileBytes().length == 0) {
            throw new DomainException(HumanResourcesErrors.invalidDocumentPayload("file is required."));
        }

        RqthCertificateDetails rqth =
                buildRqthDetails(docType, cmd.rqthExpiryDate(), cmd.rqthWorkplaceAccommodation(), null);
        ResidentPermitDetails permit =
                buildResidentPermitDetails(docType, cmd.residentPermitNumber(), cmd.residentPermitExpiryDate(), null);

        FileValidator.ValidatedFile validated =
                fileValidator.validate(cmd.originalFileName(), cmd.fileBytes(), ALLOWED_EXTENSIONS);
        StoredFileMetadata stored = fileStorageService.store(
                StorageScope.EMPLOYEE_SENSITIVE,
                "employee-documents/" + cmd.employeeId(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                cmd.fileBytes());

        EmployeeDocument doc = EmployeeDocument.create(
                cmd.employeeId(),
                category,
                docType,
                cmd.title(),
                cmd.description(),
                stored.storageKey(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                stored.sizeBytes(),
                stored.sha256Hash(),
                rqth,
                permit);

        return toResponse(documentRepository.save(doc));
    }

    @Transactional
    public EmployeeDocumentResponse update(
            UUID documentId, UpdateEmployeeDocumentCommand cmd, CurrentUser currentUser) {
        EmployeeDocument doc = documentRepository
                .findById(documentId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.documentNotFound(documentId)));

        enforceWriteAccess(doc.getEmployeeId(), doc.getCategory(), currentUser);

        EmployeeDocumentCategory newCategory = parseRequiredCategory(cmd.category());
        EmployeeDocumentType newType = parseRequiredType(cmd.documentType());
        enforceWriteAccess(doc.getEmployeeId(), newCategory, currentUser);

        if (cmd.rowVersion() == null || !doc.getRowVersion().equals(cmd.rowVersion())) {
            throw new DomainException(HumanResourcesErrors.concurrencyConflict("employee document"));
        }
        if (cmd.title() == null || cmd.title().isBlank()) {
            throw new DomainException(HumanResourcesErrors.invalidDocumentPayload("title is required."));
        }

        RqthCertificateDetails rqth =
                buildRqthDetails(newType, cmd.rqthExpiryDate(), cmd.rqthWorkplaceAccommodation(), doc.getRqthDetails());
        ResidentPermitDetails permit = buildResidentPermitDetails(
                newType, cmd.residentPermitNumber(), cmd.residentPermitExpiryDate(), doc.getResidentPermitDetails());

        String oldStorageKey = null;
        if (cmd.fileBytes() != null && cmd.fileBytes().length > 0) {
            FileValidator.ValidatedFile validated =
                    fileValidator.validate(cmd.originalFileName(), cmd.fileBytes(), ALLOWED_EXTENSIONS);
            StoredFileMetadata stored = fileStorageService.store(
                    StorageScope.EMPLOYEE_SENSITIVE,
                    "employee-documents/" + doc.getEmployeeId(),
                    validated.sanitizedFileName(),
                    validated.detectedMimeType(),
                    cmd.fileBytes());
            oldStorageKey = doc.getStorageKey();
            doc.replaceFile(
                    stored.storageKey(),
                    validated.sanitizedFileName(),
                    validated.detectedMimeType(),
                    stored.sizeBytes(),
                    stored.sha256Hash());
        }

        doc.updateMetadata(newCategory, newType, cmd.title(), cmd.description(), rqth, permit);
        EmployeeDocument saved = documentRepository.save(doc);

        if (oldStorageKey != null) {
            fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, oldStorageKey);
        }
        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID documentId, CurrentUser currentUser) {
        EmployeeDocument doc = documentRepository
                .findById(documentId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.documentNotFound(documentId)));

        enforceWriteAccess(doc.getEmployeeId(), doc.getCategory(), currentUser);

        String storageKey = doc.getStorageKey();
        documentRepository.deleteById(documentId);
        fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, storageKey);
    }

    private EmployeeDocument findAndAuthorizeRead(UUID documentId, CurrentUser currentUser) {
        EmployeeDocument doc = documentRepository
                .findById(documentId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.documentNotFound(documentId)));

        Set<UUID> subordinates = currentUser.hasPermission("employee-docs:read:team")
                        && !currentUser.hasPermission("employee-docs:read:all")
                ? findDirectSubordinates(currentUser.employeeId())
                : Set.of();

        if (!canUserReadDocument(doc, currentUser, subordinates)) {
            throw new DomainException(HumanResourcesErrors.accessDenied());
        }
        return doc;
    }

    private boolean canUserReadDocument(EmployeeDocument doc, CurrentUser user, Set<UUID> directSubordinates) {
        boolean hasSensitive = user.hasPermission("employee-docs:read:sensitive");
        if (doc.isSensitive() && !hasSensitive) {
            return false;
        }
        if (user.hasPermission("employee-docs:read:all")) {
            return true;
        }
        boolean isSelf = user.employeeId() != null && user.employeeId().equals(doc.getEmployeeId());
        if (isSelf && user.hasPermission("employee-docs:read:self")) {
            return !doc.isSensitive();
        }
        if (user.hasPermission("employee-docs:read:team") && directSubordinates.contains(doc.getEmployeeId())) {
            return !doc.isHiddenFromManager();
        }
        return false;
    }

    private void enforceWriteAccess(UUID targetEmployeeId, EmployeeDocumentCategory category, CurrentUser user) {
        if (user.hasPermission("employee-docs:write:all")) {
            return;
        }
        boolean isSelf = user.employeeId() != null && user.employeeId().equals(targetEmployeeId);
        if (isSelf && user.hasPermission("employee-docs:write:self") && !category.isSensitive()) {
            return;
        }
        throw new DomainException(HumanResourcesErrors.accessDenied());
    }

    private Set<UUID> findDirectSubordinates(UUID managerEmployeeId) {
        if (managerEmployeeId == null) {
            return Set.of();
        }
        Map<UUID, Position> latest = new HashMap<>();
        for (Position pos : positionRepository.findAllActiveOn(LocalDate.now())) {
            Position existing = latest.get(pos.getEmployeeId());
            if (existing == null || pos.getStartAt().isAfter(existing.getStartAt())) {
                latest.put(pos.getEmployeeId(), pos);
            }
        }
        Set<UUID> result = new HashSet<>();
        for (Map.Entry<UUID, Position> entry : latest.entrySet()) {
            if (managerEmployeeId.equals(entry.getValue().getManagerId())) {
                result.add(entry.getKey());
            }
        }
        return result;
    }

    private static RqthCertificateDetails buildRqthDetails(
            EmployeeDocumentType type,
            LocalDate expiryDate,
            String workplaceAccommodation,
            RqthCertificateDetails existing) {
        if (type != EmployeeDocumentType.RQTH_CERTIFICATE) {
            return null;
        }
        if (expiryDate == null) {
            throw new DomainException(HumanResourcesErrors.invalidDocumentPayload(
                    "rqthExpiryDate is mandatory for RQTH_CERTIFICATE documents."));
        }
        boolean dateChanged = existing != null && !expiryDate.equals(existing.expiryDate());
        return new RqthCertificateDetails(
                expiryDate,
                workplaceAccommodation,
                existing == null || dateChanged ? null : existing.expiryReminder30SentAt(),
                existing == null || dateChanged ? null : existing.expiryReminder7SentAt());
    }

    private static ResidentPermitDetails buildResidentPermitDetails(
            EmployeeDocumentType type, String permitNumber, LocalDate expiryDate, ResidentPermitDetails existing) {
        if (type != EmployeeDocumentType.RESIDENT_PERMIT) {
            return null;
        }
        if (permitNumber == null || permitNumber.isBlank() || expiryDate == null) {
            throw new DomainException(HumanResourcesErrors.invalidDocumentPayload(
                    "residentPermitNumber and residentPermitExpiryDate are mandatory for RESIDENT_PERMIT documents."));
        }
        boolean dateChanged = existing != null && !expiryDate.equals(existing.expiryDate());
        return new ResidentPermitDetails(
                permitNumber,
                expiryDate,
                existing == null || dateChanged ? null : existing.expiryReminder30SentAt(),
                existing == null || dateChanged ? null : existing.expiryReminder7SentAt());
    }

    private static EmployeeDocumentCategory parseRequiredCategory(String raw) {
        try {
            return EmployeeDocumentCategory.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HumanResourcesErrors.invalidDocumentPayload(ex.getMessage()));
        }
    }

    private static EmployeeDocumentCategory parseOptionalCategory(String raw) {
        return (raw == null || raw.isBlank()) ? null : parseRequiredCategory(raw);
    }

    private static EmployeeDocumentType parseRequiredType(String raw) {
        try {
            return EmployeeDocumentType.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HumanResourcesErrors.invalidDocumentPayload(ex.getMessage()));
        }
    }

    private static Set<EmployeeDocumentType> parseOptionalTypes(List<String> rawTypes) {
        if (rawTypes == null || rawTypes.isEmpty()) {
            return Set.of();
        }
        Set<EmployeeDocumentType> set = new HashSet<>();
        for (String raw : rawTypes) {
            if (raw != null && !raw.isBlank()) {
                for (String token : raw.split(",")) {
                    if (!token.isBlank()) {
                        set.add(parseRequiredType(token));
                    }
                }
            }
        }
        return set;
    }

    private static boolean matchesSearch(EmployeeDocument doc, String searchLower) {
        if (searchLower == null) {
            return true;
        }
        return doc.getTitle().toLowerCase(Locale.ROOT).contains(searchLower)
                || (doc.getDescription() != null
                        && doc.getDescription().toLowerCase(Locale.ROOT).contains(searchLower))
                || doc.getOriginalFileName().toLowerCase(Locale.ROOT).contains(searchLower);
    }

    private static EmployeeDocumentResponse toResponse(EmployeeDocument doc) {
        RqthDetailsResponse rqth = doc.getRqthDetails() == null
                ? null
                : new RqthDetailsResponse(
                        doc.getRqthDetails().expiryDate(),
                        doc.getRqthDetails().workplaceAccommodation(),
                        doc.getRqthDetails().expiryReminder30SentAt(),
                        doc.getRqthDetails().expiryReminder7SentAt());
        ResidentPermitDetailsResponse permit = doc.getResidentPermitDetails() == null
                ? null
                : new ResidentPermitDetailsResponse(
                        doc.getResidentPermitDetails().permitNumber(),
                        doc.getResidentPermitDetails().expiryDate(),
                        doc.getResidentPermitDetails().expiryReminder30SentAt(),
                        doc.getResidentPermitDetails().expiryReminder7SentAt());
        return new EmployeeDocumentResponse(
                doc.getId(),
                doc.getEmployeeId(),
                doc.getCategory().name(),
                doc.getDocumentType().name(),
                doc.isSensitive(),
                doc.getTitle(),
                doc.getDescription(),
                doc.getOriginalFileName(),
                doc.getContentType(),
                doc.getSizeBytes(),
                doc.getSha256Hash(),
                rqth,
                permit,
                doc.getCreatedAtUtc(),
                doc.getUpdatedAtUtc(),
                doc.getRowVersion());
    }
}
