package com.sirh.modules.contracts.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.modules.contracts.application.dto.ContractsDtos.CreateJobSheetCommand;
import com.sirh.modules.contracts.application.dto.ContractsDtos.DownloadedPdf;
import com.sirh.modules.contracts.application.dto.ContractsDtos.JobSheetResponse;
import com.sirh.modules.contracts.application.dto.ContractsDtos.UpdateJobSheetCommand;
import com.sirh.modules.contracts.application.ports.JobSheetRepository;
import com.sirh.modules.contracts.domain.ContractsErrors;
import com.sirh.modules.contracts.domain.JobSheet;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class JobSheetService {

    private static final Set<String> PDF_ONLY = Set.of("pdf");

    private final JobSheetRepository jobSheetRepository;
    private final HumanResourcesLookup humanResourcesLookup;
    private final FileStorageService fileStorageService;
    private final FileValidator fileValidator;

    public JobSheetService(
            JobSheetRepository jobSheetRepository,
            HumanResourcesLookup humanResourcesLookup,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        this.jobSheetRepository = jobSheetRepository;
        this.humanResourcesLookup = humanResourcesLookup;
        this.fileStorageService = fileStorageService;
        this.fileValidator = fileValidator;
    }

    @Transactional(readOnly = true)
    public JobSheetResponse getByPositionId(UUID positionId, CurrentUser currentUser) {
        JobSheet jobSheet = jobSheetRepository
                .findByPositionId(positionId)
                .orElseThrow(() -> new DomainException(ContractsErrors.jobSheetNotFoundForPosition(positionId)));
        enforceJobSheetRead(jobSheet, currentUser);
        return toResponse(jobSheet);
    }

    @Transactional(readOnly = true)
    public DownloadedPdf downloadFile(UUID jobSheetId, CurrentUser currentUser) {
        JobSheet jobSheet = jobSheetRepository
                .findById(jobSheetId)
                .orElseThrow(() -> new DomainException(ContractsErrors.jobSheetNotFound(jobSheetId)));
        enforceJobSheetRead(jobSheet, currentUser);
        byte[] content = fileStorageService.retrieve(StorageScope.EMPLOYEE_SENSITIVE, jobSheet.getStorageKey());
        return new DownloadedPdf(jobSheet.getOriginalFileName(), content);
    }

    @Transactional
    public JobSheetResponse create(CreateJobSheetCommand cmd) {
        if (cmd.positionId() == null) {
            throw new DomainException(ContractsErrors.validationError("positionId is required."));
        }
        if (cmd.title() == null || cmd.title().isBlank()) {
            throw new DomainException(ContractsErrors.validationError("title is required."));
        }
        if (cmd.fileBytes() == null || cmd.fileBytes().length == 0) {
            throw new DomainException(ContractsErrors.validationError("PDF file is required."));
        }

        HumanResourcesLookup.PositionDetailSummary position = humanResourcesLookup
                .findPositionById(cmd.positionId())
                .orElseThrow(() -> new DomainException(ContractsErrors.positionNotFound(cmd.positionId())));

        if (jobSheetRepository.existsByPositionId(position.positionId())) {
            throw new DomainException(ContractsErrors.jobSheetAlreadyExistsForPosition(position.positionId()));
        }

        FileValidator.ValidatedFile validated =
                fileValidator.validate(cmd.originalFileName(), cmd.fileBytes(), PDF_ONLY);
        StoredFileMetadata stored = fileStorageService.store(
                StorageScope.EMPLOYEE_SENSITIVE,
                "job-sheets/" + position.employeeId(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                cmd.fileBytes());

        JobSheet jobSheet = JobSheet.create(
                position.positionId(),
                position.employeeId(),
                cmd.title(),
                cmd.summary(),
                stored.storageKey(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                stored.sizeBytes(),
                stored.sha256Hash());

        return toResponse(jobSheetRepository.save(jobSheet));
    }

    @Transactional
    public JobSheetResponse update(UUID jobSheetId, UpdateJobSheetCommand cmd) {
        JobSheet jobSheet = jobSheetRepository
                .findById(jobSheetId)
                .orElseThrow(() -> new DomainException(ContractsErrors.jobSheetNotFound(jobSheetId)));

        if (cmd.rowVersion() == null || !jobSheet.getRowVersion().equals(cmd.rowVersion())) {
            throw new DomainException(ContractsErrors.concurrencyConflict("job sheet"));
        }
        if (cmd.title() == null || cmd.title().isBlank()) {
            throw new DomainException(ContractsErrors.validationError("title is required."));
        }

        String oldStorageKey = null;
        if (cmd.fileBytes() != null && cmd.fileBytes().length > 0) {
            FileValidator.ValidatedFile validated =
                    fileValidator.validate(cmd.originalFileName(), cmd.fileBytes(), PDF_ONLY);
            StoredFileMetadata stored = fileStorageService.store(
                    StorageScope.EMPLOYEE_SENSITIVE,
                    "job-sheets/" + jobSheet.getEmployeeId(),
                    validated.sanitizedFileName(),
                    validated.detectedMimeType(),
                    cmd.fileBytes());
            oldStorageKey = jobSheet.getStorageKey();
            jobSheet.replaceFile(
                    stored.storageKey(),
                    validated.sanitizedFileName(),
                    validated.detectedMimeType(),
                    stored.sizeBytes(),
                    stored.sha256Hash());
        }

        jobSheet.updateMetadata(cmd.title(), cmd.summary());
        JobSheet saved = jobSheetRepository.save(jobSheet);

        if (oldStorageKey != null) {
            fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, oldStorageKey);
        }
        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID jobSheetId) {
        JobSheet jobSheet = jobSheetRepository
                .findById(jobSheetId)
                .orElseThrow(() -> new DomainException(ContractsErrors.jobSheetNotFound(jobSheetId)));
        String storageKey = jobSheet.getStorageKey();
        jobSheetRepository.deleteById(jobSheetId);
        fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, storageKey);
    }

    private void enforceJobSheetRead(JobSheet jobSheet, CurrentUser user) {
        if (user.hasPermission("jobsheets:read:all")) {
            return;
        }
        boolean isSelf = user.employeeId() != null && user.employeeId().equals(jobSheet.getEmployeeId());
        if (isSelf && user.hasPermission("jobsheets:read:self")) {
            return;
        }
        if (user.hasPermission("jobsheets:read:team")
                && humanResourcesLookup.isDirectManagerOf(user.employeeId(), jobSheet.getEmployeeId())) {
            return;
        }
        throw new DomainException(ContractsErrors.accessDenied());
    }

    private static JobSheetResponse toResponse(JobSheet js) {
        return new JobSheetResponse(
                js.getId(),
                js.getPositionId(),
                js.getEmployeeId(),
                js.getTitle(),
                js.getSummary(),
                js.getOriginalFileName(),
                js.getContentType(),
                js.getSizeBytes(),
                js.getSha256Hash(),
                js.getCreatedAtUtc(),
                js.getUpdatedAtUtc(),
                js.getRowVersion());
    }
}
