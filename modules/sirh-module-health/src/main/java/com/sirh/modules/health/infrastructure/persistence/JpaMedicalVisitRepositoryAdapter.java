package com.sirh.modules.health.infrastructure.persistence;

import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.domain.MedicalVisit;
import com.sirh.modules.health.domain.MedicalVisit.StoredAttachment;
import com.sirh.modules.health.infrastructure.persistence.entity.MedicalVisitJpaEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaMedicalVisitRepositoryAdapter implements MedicalVisitRepository {

    private final SpringDataMedicalVisitRepository springRepo;

    public JpaMedicalVisitRepositoryAdapter(SpringDataMedicalVisitRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<MedicalVisit> findById(UUID id) {
        return springRepo.findById(id).map(JpaMedicalVisitRepositoryAdapter::toDomain);
    }

    @Override
    public List<MedicalVisit> findAll() {
        return springRepo.findAll().stream()
                .map(JpaMedicalVisitRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public List<MedicalVisit> findByEmployeeId(UUID employeeId) {
        return springRepo.findByEmployeeId(employeeId).stream()
                .map(JpaMedicalVisitRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public List<MedicalVisit> findUpcomingUnreminded(Instant fromUtc, Instant toUtc) {
        return springRepo.findUpcomingUnreminded(fromUtc, toUtc).stream()
                .map(JpaMedicalVisitRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public List<MedicalVisit> findUpcomingOpenVisits(Instant fromUtc, Instant toUtc) {
        return springRepo.findUpcomingOpenVisits(fromUtc, toUtc).stream()
                .map(JpaMedicalVisitRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public MedicalVisit save(MedicalVisit visit) {
        MedicalVisitJpaEntity entity = springRepo.findById(visit.getId()).orElseGet(MedicalVisitJpaEntity::new);
        entity.setId(visit.getId());
        entity.setEmployeeId(visit.getEmployeeId());
        entity.setVisitType(visit.getVisitType());
        entity.setScheduledAtUtc(visit.getScheduledAtUtc());
        entity.setLocation(visit.getLocation());
        entity.setDoctorName(visit.getDoctorName());
        entity.setCarriedOut(visit.isCarriedOut());
        entity.setCarriedOutAtUtc(visit.getCarriedOutAtUtc());
        entity.setNotes(visit.getNotes());
        entity.setConvocationStorageKey(visit.getConvocation().storageKey());
        entity.setConvocationFileName(visit.getConvocation().originalFileName());
        entity.setConvocationContentType(visit.getConvocation().contentType());
        entity.setConvocationSizeBytes(visit.getConvocation().sizeBytes());
        entity.setConvocationSha256Hash(visit.getConvocation().sha256Hash());
        if (visit.getReport() != null) {
            entity.setReportStorageKey(visit.getReport().storageKey());
            entity.setReportFileName(visit.getReport().originalFileName());
            entity.setReportContentType(visit.getReport().contentType());
            entity.setReportSizeBytes(visit.getReport().sizeBytes());
            entity.setReportSha256Hash(visit.getReport().sha256Hash());
        } else {
            entity.setReportStorageKey(null);
            entity.setReportFileName(null);
            entity.setReportContentType(null);
            entity.setReportSizeBytes(null);
            entity.setReportSha256Hash(null);
        }
        entity.setReminderSentAtUtc(visit.getReminderSentAtUtc());
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static MedicalVisit toDomain(MedicalVisitJpaEntity e) {
        StoredAttachment convocation = new StoredAttachment(
                e.getConvocationStorageKey(),
                e.getConvocationFileName(),
                e.getConvocationContentType(),
                e.getConvocationSizeBytes(),
                e.getConvocationSha256Hash());
        StoredAttachment report = e.getReportStorageKey() == null
                ? null
                : new StoredAttachment(
                        e.getReportStorageKey(),
                        e.getReportFileName(),
                        e.getReportContentType(),
                        e.getReportSizeBytes() != null ? e.getReportSizeBytes() : 0L,
                        e.getReportSha256Hash());
        return MedicalVisit.reconstitute(
                e.getId(),
                e.getEmployeeId(),
                e.getVisitType(),
                e.getScheduledAtUtc(),
                e.getLocation(),
                e.getDoctorName(),
                e.isCarriedOut(),
                e.getCarriedOutAtUtc(),
                e.getNotes(),
                convocation,
                report,
                e.getReminderSentAtUtc(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
