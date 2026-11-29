package com.sirh.modules.health.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.modules.health.application.dto.HealthDtos.AttachmentMetadata;
import com.sirh.modules.health.application.dto.HealthDtos.DownloadedHealthFile;
import com.sirh.modules.health.application.dto.HealthDtos.MedicalVisitResponse;
import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.domain.HealthErrors;
import com.sirh.modules.health.domain.MedicalVisit;
import com.sirh.modules.health.domain.MedicalVisit.StoredAttachment;
import com.sirh.modules.health.domain.MedicalVisitType;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class MedicalVisitService {

    public static final String PERM_READ_SELF = "medical-visits:read:self";
    public static final String PERM_READ_ALL = "medical-visits:read:all";
    public static final String PERM_WRITE = "medical-visits:write";

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp");

    private final MedicalVisitRepository visitRepository;
    private final HumanResourcesLookup humanResourcesLookup;
    private final FileStorageService fileStorageService;
    private final FileValidator fileValidator;

    public MedicalVisitService(
            MedicalVisitRepository visitRepository,
            HumanResourcesLookup humanResourcesLookup,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        this.visitRepository = visitRepository;
        this.humanResourcesLookup = humanResourcesLookup;
        this.fileStorageService = fileStorageService;
        this.fileValidator = fileValidator;
    }

    @Transactional(readOnly = true)
    public PagedResult<MedicalVisitResponse> list(
            CurrentUser actor,
            UUID employeeId,
            MedicalVisitType visitType,
            LocalDate fromDate,
            LocalDate toDate,
            Boolean carriedOut,
            PagedRequest pageRequest) {
        boolean canReadAll = actor.hasPermission(PERM_READ_ALL);
        boolean canReadSelf = actor.hasPermission(PERM_READ_SELF);
        if (!canReadAll && !canReadSelf) {
            throw new DomainException(HealthErrors.medicalVisitForbidden());
        }

        List<MedicalVisit> source;
        if (canReadAll) {
            source = employeeId != null ? visitRepository.findByEmployeeId(employeeId) : visitRepository.findAll();
        } else {
            if (actor.employeeId() == null) {
                return PagedResult.of(List.of(), pageRequest.page(), pageRequest.pageSize(), 0);
            }
            if (employeeId != null && !employeeId.equals(actor.employeeId())) {
                return PagedResult.of(List.of(), pageRequest.page(), pageRequest.pageSize(), 0);
            }
            source = visitRepository.findByEmployeeId(actor.employeeId());
        }

        Instant fromInstant =
                fromDate != null ? fromDate.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant toInstant =
                toDate != null ? toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;

        List<MedicalVisitResponse> filtered = source.stream()
                .filter(v -> visitType == null || v.getVisitType() == visitType)
                .filter(v -> fromInstant == null || !v.getScheduledAtUtc().isBefore(fromInstant))
                .filter(v -> toInstant == null || v.getScheduledAtUtc().isBefore(toInstant))
                .filter(v -> carriedOut == null || v.isCarriedOut() == carriedOut)
                .sorted(Comparator.comparing(MedicalVisit::getScheduledAtUtc).reversed())
                .map(MedicalVisitService::toResponse)
                .toList();

        return paginate(filtered, pageRequest);
    }

    @Transactional(readOnly = true)
    public MedicalVisitResponse getById(CurrentUser actor, UUID id) {
        MedicalVisit visit = findOrThrow(id);
        enforceReadAccess(actor, visit);
        return toResponse(visit);
    }

    @Transactional(readOnly = true)
    public DownloadedHealthFile downloadConvocation(CurrentUser actor, UUID id) {
        MedicalVisit visit = findOrThrow(id);
        enforceReadAccess(actor, visit);
        StoredAttachment att = visit.getConvocation();
        byte[] content = fileStorageService.retrieve(StorageScope.EMPLOYEE_SENSITIVE, att.storageKey());
        return new DownloadedHealthFile(att.originalFileName(), att.contentType(), content);
    }

    @Transactional(readOnly = true)
    public DownloadedHealthFile downloadReport(CurrentUser actor, UUID id) {
        MedicalVisit visit = findOrThrow(id);
        enforceReadAccess(actor, visit);
        StoredAttachment att = visit.getReport();
        if (att == null) {
            throw new DomainException(HealthErrors.reportNotFound());
        }
        byte[] content = fileStorageService.retrieve(StorageScope.EMPLOYEE_SENSITIVE, att.storageKey());
        return new DownloadedHealthFile(att.originalFileName(), att.contentType(), content);
    }

    @Transactional
    public MedicalVisitResponse create(
            UUID employeeId,
            MedicalVisitType visitType,
            Instant scheduledAtUtc,
            String location,
            String doctorName,
            boolean carriedOut,
            Instant carriedOutAtUtc,
            String notes,
            String convocationFileName,
            byte[] convocationBytes,
            String reportFileName,
            byte[] reportBytes) {
        if (humanResourcesLookup.findEmployeeById(employeeId).isEmpty()) {
            throw new DomainException(HealthErrors.employeeNotFound());
        }
        if (convocationBytes == null || convocationBytes.length == 0) {
            throw new DomainException(HealthErrors.convocationRequired());
        }

        String folder = "medical-visits/" + employeeId;
        StoredAttachment convocation = storeEncryptedAttachment(folder, convocationFileName, convocationBytes);
        StoredAttachment report = (reportBytes != null && reportBytes.length > 0)
                ? storeEncryptedAttachment(folder, reportFileName, reportBytes)
                : null;

        MedicalVisit visit = MedicalVisit.create(
                employeeId,
                visitType,
                scheduledAtUtc,
                location,
                doctorName,
                carriedOut,
                carriedOutAtUtc,
                notes,
                convocation,
                report);
        return toResponse(visitRepository.save(visit));
    }

    @Transactional
    public MedicalVisitResponse update(
            UUID id,
            MedicalVisitType visitType,
            Instant scheduledAtUtc,
            String location,
            String doctorName,
            boolean carriedOut,
            Instant carriedOutAtUtc,
            String notes,
            long rowVersion,
            String convocationFileName,
            byte[] convocationBytes,
            String reportFileName,
            byte[] reportBytes) {
        MedicalVisit visit = findOrThrow(id);
        if (visit.getVersion() != rowVersion) {
            throw new DomainException(HealthErrors.versionConflict());
        }

        String folder = "medical-visits/" + visit.getEmployeeId();
        String oldConvocationKey = null;
        String oldReportKey = null;

        visit.updateDetails(visitType, scheduledAtUtc, location, doctorName, carriedOut, carriedOutAtUtc, notes);

        if (convocationBytes != null && convocationBytes.length > 0) {
            oldConvocationKey = visit.getConvocation().storageKey();
            visit.replaceConvocation(storeEncryptedAttachment(folder, convocationFileName, convocationBytes));
        }
        if (reportBytes != null && reportBytes.length > 0) {
            if (visit.getReport() != null) {
                oldReportKey = visit.getReport().storageKey();
            }
            visit.attachOrReplaceReport(storeEncryptedAttachment(folder, reportFileName, reportBytes));
        }

        MedicalVisit saved = visitRepository.save(visit);
        if (oldConvocationKey != null) {
            fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, oldConvocationKey);
        }
        if (oldReportKey != null) {
            fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, oldReportKey);
        }
        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        MedicalVisit visit = findOrThrow(id);
        String convocationKey = visit.getConvocation().storageKey();
        String reportKey = visit.getReport() != null ? visit.getReport().storageKey() : null;
        visitRepository.deleteById(id);
        fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, convocationKey);
        if (reportKey != null) {
            fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, reportKey);
        }
    }

    private MedicalVisit findOrThrow(UUID id) {
        return visitRepository.findById(id).orElseThrow(() -> new DomainException(HealthErrors.medicalVisitNotFound()));
    }

    private void enforceReadAccess(CurrentUser actor, MedicalVisit visit) {
        if (actor.hasPermission(PERM_READ_ALL)) {
            return;
        }
        if (actor.hasPermission(PERM_READ_SELF)
                && actor.employeeId() != null
                && actor.employeeId().equals(visit.getEmployeeId())) {
            return;
        }
        throw new DomainException(HealthErrors.medicalVisitForbidden());
    }

    private StoredAttachment storeEncryptedAttachment(String folder, String originalFileName, byte[] bytes) {
        FileValidator.ValidatedFile validated = fileValidator.validate(originalFileName, bytes, ALLOWED_EXTENSIONS);
        StoredFileMetadata stored = fileStorageService.store(
                StorageScope.EMPLOYEE_SENSITIVE,
                folder,
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                bytes);
        return new StoredAttachment(
                stored.storageKey(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                stored.sizeBytes(),
                stored.sha256Hash());
    }

    private static MedicalVisitResponse toResponse(MedicalVisit v) {
        AttachmentMetadata convocation = new AttachmentMetadata(
                v.getConvocation().originalFileName(),
                v.getConvocation().contentType(),
                v.getConvocation().sizeBytes(),
                v.getConvocation().sha256Hash());
        AttachmentMetadata report = v.getReport() == null
                ? null
                : new AttachmentMetadata(
                        v.getReport().originalFileName(),
                        v.getReport().contentType(),
                        v.getReport().sizeBytes(),
                        v.getReport().sha256Hash());
        return new MedicalVisitResponse(
                v.getId(),
                v.getEmployeeId(),
                v.getVisitType(),
                v.getScheduledAtUtc(),
                v.getLocation(),
                v.getDoctorName(),
                v.isCarriedOut(),
                v.getCarriedOutAtUtc(),
                v.getNotes(),
                convocation,
                report,
                v.getReminderSentAtUtc(),
                v.getCreatedAtUtc(),
                v.getUpdatedAtUtc(),
                v.getVersion());
    }

    private static <T> PagedResult<T> paginate(List<T> items, PagedRequest req) {
        int total = items.size();
        int from = Math.min((req.page() - 1) * req.pageSize(), total);
        int to = Math.min(from + req.pageSize(), total);
        return PagedResult.of(items.subList(from, to), req.page(), req.pageSize(), total);
    }
}
