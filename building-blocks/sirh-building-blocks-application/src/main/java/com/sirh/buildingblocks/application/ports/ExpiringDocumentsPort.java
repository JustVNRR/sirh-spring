package com.sirh.buildingblocks.application.ports;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ExpiringDocumentsPort {

    List<ExpiringDocumentItem> findExpiringDocuments(LocalDate minExpiryDate, LocalDate maxExpiryDate);

    void markExpiryReminder30Sent(UUID documentId, Instant sentAtUtc);

    void markExpiryReminder7Sent(UUID documentId, Instant sentAtUtc);

    record ExpiringDocumentItem(
            UUID documentId,
            UUID employeeId,
            String documentType,
            String title,
            LocalDate expiryDate,
            Instant reminder30SentAt,
            Instant reminder7SentAt) {}
}
