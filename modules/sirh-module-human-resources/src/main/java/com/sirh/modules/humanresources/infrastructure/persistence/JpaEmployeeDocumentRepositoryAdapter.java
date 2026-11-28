package com.sirh.modules.humanresources.infrastructure.persistence;

import com.sirh.modules.humanresources.application.ports.EmployeeDocumentRepository;
import com.sirh.modules.humanresources.domain.EmployeeDocument;
import com.sirh.modules.humanresources.domain.EmployeeDocument.ResidentPermitDetails;
import com.sirh.modules.humanresources.domain.EmployeeDocument.RqthCertificateDetails;
import com.sirh.modules.humanresources.infrastructure.persistence.entity.EmployeeDocumentJpaEntity;
import com.sirh.modules.humanresources.infrastructure.persistence.entity.ResidentPermitDetailsJpaEntity;
import com.sirh.modules.humanresources.infrastructure.persistence.entity.RqthCertificateDetailsJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaEmployeeDocumentRepositoryAdapter implements EmployeeDocumentRepository {

    private final SpringDataEmployeeDocumentRepository springRepo;

    public JpaEmployeeDocumentRepositoryAdapter(SpringDataEmployeeDocumentRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<EmployeeDocument> findById(UUID id) {
        return springRepo.findById(id).map(JpaEmployeeDocumentRepositoryAdapter::toDomain);
    }

    @Override
    public List<EmployeeDocument> findAll() {
        return springRepo.findAll().stream()
                .map(JpaEmployeeDocumentRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public List<EmployeeDocument> findByEmployeeId(UUID employeeId) {
        return springRepo.findByEmployeeId(employeeId).stream()
                .map(JpaEmployeeDocumentRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public EmployeeDocument save(EmployeeDocument doc) {
        EmployeeDocumentJpaEntity entity =
                springRepo.findById(doc.getId()).orElseGet(EmployeeDocumentJpaEntity::new);
        entity.setId(doc.getId());
        entity.setEmployeeId(doc.getEmployeeId());
        entity.setCategory(doc.getCategory());
        entity.setDocumentType(doc.getDocumentType());
        entity.setTitle(doc.getTitle());
        entity.setDescription(doc.getDescription());
        entity.setStorageKey(doc.getStorageKey());
        entity.setOriginalFileName(doc.getOriginalFileName());
        entity.setContentType(doc.getContentType());
        entity.setSizeBytes(doc.getSizeBytes());
        entity.setSha256Hash(doc.getSha256Hash());

        if (doc.getRqthDetails() != null) {
            RqthCertificateDetailsJpaEntity rqth =
                    entity.getRqthDetails() != null ? entity.getRqthDetails() : new RqthCertificateDetailsJpaEntity();
            rqth.setExpiryDate(doc.getRqthDetails().expiryDate());
            rqth.setWorkplaceAccommodation(doc.getRqthDetails().workplaceAccommodation());
            rqth.setExpiryReminder30SentAt(doc.getRqthDetails().expiryReminder30SentAt());
            rqth.setExpiryReminder7SentAt(doc.getRqthDetails().expiryReminder7SentAt());
            entity.setRqthDetails(rqth);
        } else {
            entity.setRqthDetails(null);
        }

        if (doc.getResidentPermitDetails() != null) {
            ResidentPermitDetailsJpaEntity permit = entity.getResidentPermitDetails() != null
                    ? entity.getResidentPermitDetails()
                    : new ResidentPermitDetailsJpaEntity();
            permit.setPermitNumber(doc.getResidentPermitDetails().permitNumber());
            permit.setExpiryDate(doc.getResidentPermitDetails().expiryDate());
            permit.setExpiryReminder30SentAt(doc.getResidentPermitDetails().expiryReminder30SentAt());
            permit.setExpiryReminder7SentAt(doc.getResidentPermitDetails().expiryReminder7SentAt());
            entity.setResidentPermitDetails(permit);
        } else {
            entity.setResidentPermitDetails(null);
        }

        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static EmployeeDocument toDomain(EmployeeDocumentJpaEntity e) {
        RqthCertificateDetails rqth = e.getRqthDetails() == null
                ? null
                : new RqthCertificateDetails(
                        e.getRqthDetails().getExpiryDate(),
                        e.getRqthDetails().getWorkplaceAccommodation(),
                        e.getRqthDetails().getExpiryReminder30SentAt(),
                        e.getRqthDetails().getExpiryReminder7SentAt());
        ResidentPermitDetails permit = e.getResidentPermitDetails() == null
                ? null
                : new ResidentPermitDetails(
                        e.getResidentPermitDetails().getPermitNumber(),
                        e.getResidentPermitDetails().getExpiryDate(),
                        e.getResidentPermitDetails().getExpiryReminder30SentAt(),
                        e.getResidentPermitDetails().getExpiryReminder7SentAt());
        return EmployeeDocument.reconstitute(
                e.getId(),
                e.getEmployeeId(),
                e.getCategory(),
                e.getDocumentType(),
                e.getTitle(),
                e.getDescription(),
                e.getStorageKey(),
                e.getOriginalFileName(),
                e.getContentType(),
                e.getSizeBytes(),
                e.getSha256Hash(),
                rqth,
                permit,
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
