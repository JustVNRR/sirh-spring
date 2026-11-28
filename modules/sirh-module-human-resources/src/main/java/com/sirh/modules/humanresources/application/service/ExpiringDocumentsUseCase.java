package com.sirh.modules.humanresources.application.service;

import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort;
import com.sirh.modules.humanresources.application.ports.EmployeeDocumentRepository;
import com.sirh.modules.humanresources.domain.EmployeeDocument;
import com.sirh.modules.humanresources.domain.EmployeeDocumentType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class ExpiringDocumentsUseCase implements ExpiringDocumentsPort {

    private final EmployeeDocumentRepository documentRepository;

    public ExpiringDocumentsUseCase(EmployeeDocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpiringDocumentItem> findExpiringDocuments(LocalDate minExpiryDate, LocalDate maxExpiryDate) {
        List<ExpiringDocumentItem> results = new ArrayList<>();
        for (EmployeeDocument doc : documentRepository.findAll()) {
            if (doc.getDocumentType() == EmployeeDocumentType.RQTH_CERTIFICATE && doc.getRqthDetails() != null) {
                LocalDate expiry = doc.getRqthDetails().expiryDate();
                if (!expiry.isBefore(minExpiryDate) && !expiry.isAfter(maxExpiryDate)) {
                    results.add(new ExpiringDocumentItem(
                            doc.getId(),
                            doc.getEmployeeId(),
                            doc.getDocumentType().name(),
                            doc.getTitle(),
                            expiry,
                            doc.getRqthDetails().expiryReminder30SentAt(),
                            doc.getRqthDetails().expiryReminder7SentAt()));
                }
            } else if (doc.getDocumentType() == EmployeeDocumentType.RESIDENT_PERMIT
                    && doc.getResidentPermitDetails() != null) {
                LocalDate expiry = doc.getResidentPermitDetails().expiryDate();
                if (!expiry.isBefore(minExpiryDate) && !expiry.isAfter(maxExpiryDate)) {
                    results.add(new ExpiringDocumentItem(
                            doc.getId(),
                            doc.getEmployeeId(),
                            doc.getDocumentType().name(),
                            doc.getTitle(),
                            expiry,
                            doc.getResidentPermitDetails().expiryReminder30SentAt(),
                            doc.getResidentPermitDetails().expiryReminder7SentAt()));
                }
            }
        }
        return results;
    }

    @Override
    @Transactional
    public void markExpiryReminder30Sent(UUID documentId, Instant sentAtUtc) {
        documentRepository.findById(documentId).ifPresent(doc -> {
            doc.markExpiryReminder30Sent(sentAtUtc);
            documentRepository.save(doc);
        });
    }

    @Override
    @Transactional
    public void markExpiryReminder7Sent(UUID documentId, Instant sentAtUtc) {
        documentRepository.findById(documentId).ifPresent(doc -> {
            doc.markExpiryReminder7Sent(sentAtUtc);
            documentRepository.save(doc);
        });
    }
}
