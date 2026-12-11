package com.sirh.modules.internallife.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.application.ports.NotificationCategories;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishNotificationItem;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.DownloadedInternalFile;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.RseAttachmentMetadata;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.RseIdeaResponse;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.TreatRseIdeaRequest;
import com.sirh.modules.internallife.application.ports.RseIdeaRepository;
import com.sirh.modules.internallife.domain.InternalLifeErrors;
import com.sirh.modules.internallife.domain.RseIdea;
import com.sirh.modules.internallife.domain.RseIdea.IdeaAttachment;
import com.sirh.modules.internallife.domain.RseIdeaStatus;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class RseIdeaService {

    public static final String PERM_READ_SELF = "rse:read:self";
    public static final String PERM_READ_ALL = "rse:read:all";
    public static final String PERM_WRITE = "rse:write";
    public static final String PERM_TREAT = "rse:treat";

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp");

    private static final int MAX_NOTIFICATION_SUBJECT_LENGTH = 200;
    private static final int MAX_NOTIFICATION_CONTENT_LENGTH = 2000;

    private final RseIdeaRepository repository;
    private final OrganizationLookup organizationLookup;
    private final FileStorageService fileStorageService;
    private final FileValidator fileValidator;
    private final NotificationPublisher notificationPublisher;
    private final Clock clock;

    public RseIdeaService(
            RseIdeaRepository repository,
            OrganizationLookup organizationLookup,
            FileStorageService fileStorageService,
            FileValidator fileValidator,
            NotificationPublisher notificationPublisher,
            Clock clock) {
        this.repository = repository;
        this.organizationLookup = organizationLookup;
        this.fileStorageService = fileStorageService;
        this.fileValidator = fileValidator;
        this.notificationPublisher = notificationPublisher;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PagedResult<RseIdeaResponse> list(
            CurrentUser actor, UUID locationId, RseIdeaStatus status, Boolean mineOnly, PagedRequest pageRequest) {
        boolean canReadAll = actor.hasPermission(PERM_READ_ALL) || actor.hasPermission(PERM_TREAT);
        boolean canReadSelf = actor.hasPermission(PERM_READ_SELF);
        if (!canReadAll && !canReadSelf) {
            throw new DomainException(InternalLifeErrors.rseIdeaForbidden());
        }

        List<RseIdea> source;
        if (!canReadAll || Boolean.TRUE.equals(mineOnly)) {
            if (actor.employeeId() == null) {
                return PagedResult.of(List.of(), pageRequest.page(), pageRequest.pageSize(), 0);
            }
            source = repository.findByAuthorEmployeeId(actor.employeeId());
        } else {
            source = repository.findAll();
        }

        List<RseIdeaResponse> items = source.stream()
                .filter(i -> locationId == null || locationId.equals(i.getLocationId()))
                .filter(i -> status == null || status == i.getStatus())
                .sorted(Comparator.comparing(RseIdea::getCreatedAtUtc, Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .map(RseIdeaService::toResponse)
                .toList();

        int total = items.size();
        int from = Math.min((pageRequest.page() - 1) * pageRequest.pageSize(), total);
        int to = Math.min(from + pageRequest.pageSize(), total);
        return PagedResult.of(items.subList(from, to), pageRequest.page(), pageRequest.pageSize(), total);
    }

    @Transactional(readOnly = true)
    public RseIdeaResponse getById(CurrentUser actor, UUID id) {
        RseIdea idea = findOrThrow(id);
        enforceReadAccess(actor, idea);
        return toResponse(idea);
    }

    @Transactional(readOnly = true)
    public DownloadedInternalFile downloadAttachment(CurrentUser actor, UUID id) {
        RseIdea idea = findOrThrow(id);
        enforceReadAccess(actor, idea);
        IdeaAttachment att = idea.getAttachment();
        if (att == null) {
            throw new DomainException(InternalLifeErrors.rseAttachmentNotFound());
        }
        byte[] content = fileStorageService.retrieve(StorageScope.EMPLOYEE_SENSITIVE, att.storageKey());
        return new DownloadedInternalFile(att.originalFileName(), att.contentType(), content);
    }

    @Transactional
    public RseIdeaResponse create(
            CurrentUser actor,
            UUID locationId,
            String title,
            String description,
            String attachmentFileName,
            byte[] attachmentBytes) {
        if (actor.employeeId() == null) {
            throw new DomainException(InternalLifeErrors.rseIdeaForbidden());
        }
        validateLocation(locationId);
        IdeaAttachment attachment = (attachmentBytes != null && attachmentBytes.length > 0)
                ? storeEncryptedAttachment(actor.employeeId(), attachmentFileName, attachmentBytes)
                : null;
        RseIdea idea = RseIdea.create(actor.employeeId(), locationId, title, description, attachment);
        return toResponse(repository.save(idea));
    }

    @Transactional
    public RseIdeaResponse updateByAuthor(
            CurrentUser actor,
            UUID id,
            UUID locationId,
            String title,
            String description,
            long rowVersion,
            String attachmentFileName,
            byte[] newAttachmentBytes) {
        RseIdea idea = findOrThrow(id);
        if (actor.employeeId() == null || !actor.employeeId().equals(idea.getAuthorEmployeeId())) {
            throw new DomainException(InternalLifeErrors.rseIdeaForbidden());
        }
        if (idea.getStatus() != RseIdeaStatus.SUBMITTED) {
            throw new DomainException(InternalLifeErrors.rseIdeaLocked());
        }
        if (idea.getVersion() != rowVersion) {
            throw new DomainException(InternalLifeErrors.versionConflict());
        }
        validateLocation(locationId);

        String oldKey = null;
        idea.updateByAuthor(locationId, title, description);
        if (newAttachmentBytes != null && newAttachmentBytes.length > 0) {
            if (idea.getAttachment() != null) {
                oldKey = idea.getAttachment().storageKey();
            }
            idea.replaceAttachment(
                    storeEncryptedAttachment(actor.employeeId(), attachmentFileName, newAttachmentBytes));
        }

        RseIdea saved = repository.save(idea);
        if (oldKey != null) {
            fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, oldKey);
        }
        return toResponse(saved);
    }

    @Transactional
    public RseIdeaResponse treat(CurrentUser actor, UUID id, TreatRseIdeaRequest req) {
        RseIdea idea = findOrThrow(id);
        if (req.status() == RseIdeaStatus.SUBMITTED) {
            throw new DomainException(InternalLifeErrors.invalidRseStatusTransition());
        }
        idea.treat(req.status(), req.hrComment(), actor.userId(), clock.instant());
        RseIdea saved = repository.save(idea);

        String statusLabel =
                switch (saved.getStatus()) {
                    case IN_REVIEW -> "En cours d'étude";
                    case TREATED -> "Traitée";
                    case REJECTED -> "Refusée";
                    default -> saved.getStatus().name();
                };
        String subject = truncateWithEllipsis(
                "Mise à jour de votre idée RSE : " + saved.getTitle(), MAX_NOTIFICATION_SUBJECT_LENGTH);
        String commentSuffix = (req.hrComment() == null || req.hrComment().isBlank())
                ? ""
                : " Commentaire RH : " + req.hrComment().trim();
        String content = truncateWithEllipsis(
                "Votre idée « " + saved.getTitle() + " » est passée au statut « " + statusLabel + " »." + commentSuffix,
                MAX_NOTIFICATION_CONTENT_LENGTH);

        notificationPublisher.publish(new PublishNotificationItem(
                saved.getAuthorEmployeeId(),
                NotificationCategories.RSE_UPDATE,
                "RseIdea",
                saved.getId(),
                subject,
                content,
                null,
                false));

        return toResponse(saved);
    }

    private static String truncateWithEllipsis(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength - 3) + "...";
    }

    @Transactional
    public void delete(CurrentUser actor, UUID id) {
        RseIdea idea = findOrThrow(id);
        boolean canTreat = actor.hasPermission(PERM_TREAT);
        boolean isAuthor = actor.employeeId() != null && actor.employeeId().equals(idea.getAuthorEmployeeId());
        if (!canTreat && (!isAuthor || idea.getStatus() != RseIdeaStatus.SUBMITTED)) {
            throw new DomainException(InternalLifeErrors.rseIdeaForbidden());
        }
        String key = idea.getAttachment() != null ? idea.getAttachment().storageKey() : null;
        repository.deleteById(id);
        if (key != null) {
            fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, key);
        }
    }

    private RseIdea findOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> new DomainException(InternalLifeErrors.rseIdeaNotFound()));
    }

    private void enforceReadAccess(CurrentUser actor, RseIdea idea) {
        if (actor.hasPermission(PERM_READ_ALL) || actor.hasPermission(PERM_TREAT)) {
            return;
        }
        if (actor.hasPermission(PERM_READ_SELF)
                && actor.employeeId() != null
                && actor.employeeId().equals(idea.getAuthorEmployeeId())) {
            return;
        }
        throw new DomainException(InternalLifeErrors.rseIdeaForbidden());
    }

    private void validateLocation(UUID locationId) {
        if (locationId != null
                && organizationLookup.findLocationById(locationId).isEmpty()) {
            throw new DomainException(InternalLifeErrors.locationNotFound());
        }
    }

    private IdeaAttachment storeEncryptedAttachment(UUID authorEmployeeId, String fileName, byte[] bytes) {
        FileValidator.ValidatedFile validated = fileValidator.validate(fileName, bytes, ALLOWED_EXTENSIONS);
        StoredFileMetadata stored = fileStorageService.store(
                StorageScope.EMPLOYEE_SENSITIVE,
                "rse-ideas/" + authorEmployeeId,
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                bytes);
        return new IdeaAttachment(
                stored.storageKey(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                stored.sizeBytes(),
                stored.sha256Hash());
    }

    private static RseIdeaResponse toResponse(RseIdea i) {
        RseAttachmentMetadata att = i.getAttachment() == null
                ? null
                : new RseAttachmentMetadata(
                        i.getAttachment().originalFileName(),
                        i.getAttachment().contentType(),
                        i.getAttachment().sizeBytes(),
                        i.getAttachment().sha256Hash());
        return new RseIdeaResponse(
                i.getId(),
                i.getAuthorEmployeeId(),
                i.getLocationId(),
                i.getTitle(),
                i.getDescription(),
                i.getStatus(),
                i.getHrComment(),
                i.getTreatedByUserId(),
                i.getTreatedAtUtc(),
                att,
                i.getCreatedAtUtc(),
                i.getUpdatedAtUtc(),
                i.getVersion());
    }
}
