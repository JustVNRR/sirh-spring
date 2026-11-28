package com.sirh.modules.internallife.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.CommonDocumentResponse;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.DownloadedInternalFile;
import com.sirh.modules.internallife.application.ports.CommonDocumentRepository;
import com.sirh.modules.internallife.domain.CommonDocument;
import com.sirh.modules.internallife.domain.CommonDocumentCategory;
import com.sirh.modules.internallife.domain.InternalLifeErrors;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class CommonDocumentService {

    public static final String PERM_READ = "common-docs:read";
    public static final String PERM_WRITE = "common-docs:write";
    public static final String PERM_WRITE_CSE = "common-docs:write:cse";
    public static final String PERM_WELCOME_KITS_WRITE = "welcome-kits:write";

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp");

    private final CommonDocumentRepository documentRepository;
    private final OrganizationLookup organizationLookup;
    private final FileStorageService fileStorageService;
    private final FileValidator fileValidator;

    public CommonDocumentService(
            CommonDocumentRepository documentRepository,
            OrganizationLookup organizationLookup,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        this.documentRepository = documentRepository;
        this.organizationLookup = organizationLookup;
        this.fileStorageService = fileStorageService;
        this.fileValidator = fileValidator;
    }

    @Transactional(readOnly = true)
    public PagedResult<CommonDocumentResponse> list(
            UUID companyId,
            CommonDocumentCategory category,
            Boolean isWelcomeKit,
            UUID contractTypeId,
            Boolean archived,
            String search,
            PagedRequest pageRequest) {
        String normalizedSearch =
                (search == null || search.isBlank()) ? null : search.trim().toLowerCase(Locale.ROOT);

        List<CommonDocumentResponse> items = documentRepository.findAll().stream()
                .filter(d -> companyId == null
                        || d.getCompanyId() == null
                        || companyId.equals(d.getCompanyId()))
                .filter(d -> category == null || d.getCategory() == category)
                .filter(d -> isWelcomeKit == null || d.isWelcomeKit() == isWelcomeKit)
                .filter(d -> contractTypeId == null
                        || d.getContractTypeId() == null
                        || contractTypeId.equals(d.getContractTypeId()))
                .filter(d -> archived == null || d.isArchived() == archived)
                .filter(d -> normalizedSearch == null || matchesSearch(d, normalizedSearch))
                .sorted(Comparator.comparing(
                                CommonDocument::getCreatedAtUtc, Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .map(CommonDocumentService::toResponse)
                .toList();

        return paginate(items, pageRequest);
    }

    @Transactional(readOnly = true)
    public CommonDocumentResponse getById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public DownloadedInternalFile download(UUID id) {
        CommonDocument doc = findOrThrow(id);
        byte[] content = fileStorageService.retrieve(StorageScope.COMMON_PUBLIC, doc.getStorageKey());
        return new DownloadedInternalFile(doc.getOriginalFileName(), doc.getContentType(), content);
    }

    @Transactional
    public CommonDocumentResponse create(
            CurrentUser actor,
            UUID companyId,
            UUID contractTypeId,
            CommonDocumentCategory category,
            String title,
            String description,
            boolean isWelcomeKit,
            String originalFileName,
            byte[] fileBytes) {
        enforceWritePermission(actor, category, isWelcomeKit);
        validateReferences(companyId, contractTypeId);
        if (fileBytes == null || fileBytes.length == 0) {
            throw new DomainException(InternalLifeErrors.fileRequired());
        }

        FileValidator.ValidatedFile validated = fileValidator.validate(originalFileName, fileBytes, ALLOWED_EXTENSIONS);
        StoredFileMetadata stored = fileStorageService.store(
                StorageScope.COMMON_PUBLIC,
                "common-documents/" + category.name().toLowerCase(Locale.ROOT),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                fileBytes);

        CommonDocument doc = CommonDocument.create(
                companyId,
                contractTypeId,
                category,
                title,
                description,
                isWelcomeKit,
                stored.storageKey(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                stored.sizeBytes(),
                stored.sha256Hash());
        return toResponse(documentRepository.save(doc));
    }

    @Transactional
    public CommonDocumentResponse update(
            CurrentUser actor,
            UUID id,
            UUID companyId,
            UUID contractTypeId,
            CommonDocumentCategory category,
            String title,
            String description,
            boolean isWelcomeKit,
            long rowVersion,
            String originalFileName,
            byte[] newFileBytes) {
        CommonDocument doc = findOrThrow(id);
        enforceWritePermission(actor, doc.getCategory(), doc.isWelcomeKit());
        enforceWritePermission(actor, category, isWelcomeKit);
        if (doc.getVersion() != rowVersion) {
            throw new DomainException(InternalLifeErrors.versionConflict());
        }
        validateReferences(companyId, contractTypeId);

        String oldStorageKey = null;
        doc.updateMetadata(companyId, contractTypeId, category, title, description, isWelcomeKit);
        if (newFileBytes != null && newFileBytes.length > 0) {
            FileValidator.ValidatedFile validated =
                    fileValidator.validate(originalFileName, newFileBytes, ALLOWED_EXTENSIONS);
            StoredFileMetadata stored = fileStorageService.store(
                    StorageScope.COMMON_PUBLIC,
                    "common-documents/" + category.name().toLowerCase(Locale.ROOT),
                    validated.sanitizedFileName(),
                    validated.detectedMimeType(),
                    newFileBytes);
            oldStorageKey = doc.getStorageKey();
            doc.replaceFile(
                    stored.storageKey(),
                    validated.sanitizedFileName(),
                    validated.detectedMimeType(),
                    stored.sizeBytes(),
                    stored.sha256Hash());
        }

        CommonDocument saved = documentRepository.save(doc);
        if (oldStorageKey != null) {
            fileStorageService.delete(StorageScope.COMMON_PUBLIC, oldStorageKey);
        }
        return toResponse(saved);
    }

    @Transactional
    public void setArchived(CurrentUser actor, UUID id, boolean archived) {
        CommonDocument doc = findOrThrow(id);
        enforceWritePermission(actor, doc.getCategory(), doc.isWelcomeKit());
        doc.setArchived(archived);
        documentRepository.save(doc);
    }

    @Transactional
    public void delete(CurrentUser actor, UUID id) {
        CommonDocument doc = findOrThrow(id);
        enforceWritePermission(actor, doc.getCategory(), doc.isWelcomeKit());
        String key = doc.getStorageKey();
        documentRepository.deleteById(id);
        fileStorageService.delete(StorageScope.COMMON_PUBLIC, key);
    }

    private CommonDocument findOrThrow(UUID id) {
        return documentRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(InternalLifeErrors.commonDocumentNotFound()));
    }

    private void enforceWritePermission(CurrentUser actor, CommonDocumentCategory category, boolean isWelcomeKit) {
        if (actor.hasPermission(PERM_WRITE)) {
            return;
        }
        if (isWelcomeKit && actor.hasPermission(PERM_WELCOME_KITS_WRITE)) {
            return;
        }
        if (category.isCseCategory() && !isWelcomeKit && actor.hasPermission(PERM_WRITE_CSE)) {
            return;
        }
        throw new DomainException(InternalLifeErrors.commonDocumentForbidden());
    }

    private void validateReferences(UUID companyId, UUID contractTypeId) {
        if (companyId != null && organizationLookup.findCompanyById(companyId).isEmpty()) {
            throw new DomainException(InternalLifeErrors.companyNotFound());
        }
        if (contractTypeId != null
                && organizationLookup.findContractTypeById(contractTypeId).isEmpty()) {
            throw new DomainException(InternalLifeErrors.contractTypeNotFound());
        }
    }

    private static boolean matchesSearch(CommonDocument doc, String search) {
        if (doc.getTitle().toLowerCase(Locale.ROOT).contains(search)) {
            return true;
        }
        return doc.getDescription() != null
                && doc.getDescription().toLowerCase(Locale.ROOT).contains(search);
    }

    private static CommonDocumentResponse toResponse(CommonDocument d) {
        return new CommonDocumentResponse(
                d.getId(),
                d.getCompanyId(),
                d.getContractTypeId(),
                d.getCategory(),
                d.getTitle(),
                d.getDescription(),
                d.isWelcomeKit(),
                d.isArchived(),
                d.getOriginalFileName(),
                d.getContentType(),
                d.getSizeBytes(),
                d.getSha256Hash(),
                d.getCreatedAtUtc(),
                d.getUpdatedAtUtc(),
                d.getVersion());
    }

    private static <T> PagedResult<T> paginate(List<T> items, PagedRequest req) {
        int total = items.size();
        int from = Math.min((req.page() - 1) * req.pageSize(), total);
        int to = Math.min(from + req.pageSize(), total);
        return PagedResult.of(items.subList(from, to), req.page(), req.pageSize(), total);
    }
}
