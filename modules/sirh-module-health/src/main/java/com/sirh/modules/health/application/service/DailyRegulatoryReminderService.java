package com.sirh.modules.health.application.service;

import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort.ExpiringDocumentItem;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup.EmployeeSummary;
import com.sirh.buildingblocks.application.ports.NotificationEventTypes;
import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup;
import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup.NotificationPolicySnapshot;
import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup.ReminderDispatchKey;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.NotificationPublishResult;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishEventNotificationRequest;
import com.sirh.modules.health.application.dto.HealthDtos.ReminderRunSummary;
import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.domain.MedicalVisit;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionOperations;

public class DailyRegulatoryReminderService {

    public static final ZoneId PARIS_ZONE = ZoneId.of("Europe/Paris");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Logger LOGGER = LoggerFactory.getLogger(DailyRegulatoryReminderService.class);

    private final MedicalVisitRepository medicalVisitRepository;
    private final NotificationPublisher notificationPublisher;
    private final NotificationPolicyLookup policyLookup;
    private final ExpiringDocumentsPort expiringDocumentsPort;
    private final HumanResourcesLookup humanResourcesLookup;
    private final Clock clock;
    private final ZoneId reminderZone;
    private final TransactionOperations transactionOperations;

    public DailyRegulatoryReminderService(
            MedicalVisitRepository medicalVisitRepository,
            NotificationPublisher notificationPublisher,
            NotificationPolicyLookup policyLookup,
            ExpiringDocumentsPort expiringDocumentsPort,
            HumanResourcesLookup humanResourcesLookup,
            Clock clock) {
        this(
                medicalVisitRepository,
                notificationPublisher,
                policyLookup,
                expiringDocumentsPort,
                humanResourcesLookup,
                clock,
                PARIS_ZONE,
                TransactionOperations.withoutTransaction());
    }

    public DailyRegulatoryReminderService(
            MedicalVisitRepository medicalVisitRepository,
            NotificationPublisher notificationPublisher,
            NotificationPolicyLookup policyLookup,
            ExpiringDocumentsPort expiringDocumentsPort,
            HumanResourcesLookup humanResourcesLookup,
            Clock clock,
            ZoneId reminderZone,
            TransactionOperations transactionOperations) {
        this.medicalVisitRepository = medicalVisitRepository;
        this.notificationPublisher = notificationPublisher;
        this.policyLookup = policyLookup;
        this.expiringDocumentsPort = expiringDocumentsPort;
        this.humanResourcesLookup = humanResourcesLookup;
        this.clock = clock;
        this.reminderZone = reminderZone != null ? reminderZone : PARIS_ZONE;
        this.transactionOperations =
                transactionOperations != null ? transactionOperations : TransactionOperations.withoutTransaction();
    }

    public ReminderRunSummary runDailyChecks() {
        Instant nowUtc = clock.instant();
        LocalDate todayLocal = LocalDate.now(clock.withZone(reminderZone));

        Optional<NotificationPolicySnapshot> visitPolicyOpt =
                policyLookup.findPolicy(NotificationEventTypes.MEDICAL_VISIT_REMINDER);
        Optional<NotificationPolicySnapshot> rqthPolicyOpt =
                policyLookup.findPolicy(NotificationEventTypes.RQTH_EXPIRY_ALERT);
        Optional<NotificationPolicySnapshot> permitPolicyOpt =
                policyLookup.findPolicy(NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT);

        List<VisitCandidate> visitCandidates = collectVisitCandidates(nowUtc, visitPolicyOpt);
        List<DocCandidate> docCandidates = collectDocCandidates(todayLocal, rqthPolicyOpt, permitPolicyOpt);

        List<ReminderDispatchKey> allKeys = new ArrayList<>(visitCandidates.size() + docCandidates.size());
        for (VisitCandidate candidate : visitCandidates) {
            allKeys.add(candidate.key());
        }
        for (DocCandidate candidate : docCandidates) {
            allKeys.add(candidate.key());
        }

        if (allKeys.isEmpty()) {
            return new ReminderRunSummary(0, 0, 0, 0);
        }

        Set<ReminderDispatchKey> existingDispatches = policyLookup.findExistingDispatches(allKeys);
        List<PublishEventNotificationRequest> requestsToPublish = new ArrayList<>();
        List<ReminderDispatchKey> dispatchesToRecord = new ArrayList<>();
        List<MedicalVisit> visitsToMark = new ArrayList<>();
        int visitRemindersSent = 0;
        int documentExpiryAlertsSent = 0;

        List<VisitCandidate> pendingVisits = visitCandidates.stream()
                .filter(c -> !existingDispatches.contains(c.key()))
                .toList();
        if (!pendingVisits.isEmpty()) {
            DateTimeFormatter localDateTimeFmt =
                    DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm").withZone(reminderZone);
            Map<UUID, Optional<EmployeeSummary>> employeeCache = new HashMap<>();
            for (VisitCandidate candidate : pendingVisits) {
                MedicalVisit visit = candidate.visit();
                Optional<EmployeeSummary> empOpt =
                        employeeCache.computeIfAbsent(visit.getEmployeeId(), humanResourcesLookup::findEmployeeById);
                if (empOpt.isEmpty() || !empOpt.get().active()) {
                    continue;
                }
                EmployeeSummary emp = empOpt.get();
                String formattedDateTime = localDateTimeFmt.format(visit.getScheduledAtUtc());
                String formattedDate = DATE_FMT.format(visit.getScheduledAtUtc().atZone(reminderZone));
                String locationPart =
                        visit.getLocation() != null && !visit.getLocation().isBlank()
                                ? " (" + visit.getLocation().trim() + ")"
                                : "";
                String subject = "Rappel : visite médicale prévue le " + formattedDate;
                String content = "Bonjour " + emp.firstName()
                        + ", votre visite médicale ("
                        + visit.getVisitType().name()
                        + ") est planifiée le "
                        + formattedDateTime
                        + locationPart
                        + ".";

                requestsToPublish.add(new PublishEventNotificationRequest(
                        NotificationEventTypes.MEDICAL_VISIT_REMINDER,
                        visit.getEmployeeId(),
                        "MedicalVisit",
                        visit.getId(),
                        subject,
                        content));
                dispatchesToRecord.add(candidate.key());
                visitsToMark.add(visit);
                visitRemindersSent++;
            }
        }

        Map<UUID, Optional<EmployeeSummary>> docEmployeeCache = new HashMap<>();
        for (DocCandidate candidate : docCandidates) {
            if (existingDispatches.contains(candidate.key())) {
                continue;
            }
            ExpiringDocumentItem doc = candidate.doc();
            boolean isPermit = "RESIDENT_PERMIT".equalsIgnoreCase(doc.documentType());
            String docLabel = isPermit ? "Titre de séjour" : "Certificat RQTH";
            String expiryFormatted = DATE_FMT.format(doc.expiryDate());
            String empName = docEmployeeCache
                    .computeIfAbsent(doc.employeeId(), humanResourcesLookup::findEmployeeById)
                    .map(e -> e.firstName() + " " + e.lastName())
                    .orElse("Salarié");

            String subject =
                    "Alerte échéance (" + candidate.threshold() + "j) : " + docLabel + " expire le " + expiryFormatted;
            String content = docLabel + " \"" + doc.title() + "\" de " + empName + " expire le " + expiryFormatted
                    + " (J-" + Math.max(0, candidate.daysRemaining()) + "). Merci d'anticiper son renouvellement.";

            requestsToPublish.add(new PublishEventNotificationRequest(
                    candidate.policy().eventType(),
                    doc.employeeId(),
                    candidate.key().referenceEntity(),
                    doc.documentId(),
                    subject,
                    content));
            dispatchesToRecord.add(candidate.key());
            documentExpiryAlertsSent++;
        }

        NotificationPublishResult publishResult = requestsToPublish.isEmpty()
                ? new NotificationPublishResult(0, 0)
                : notificationPublisher.publishEventBatch(requestsToPublish);

        if (!dispatchesToRecord.isEmpty()) {
            policyLookup.recordDispatches(dispatchesToRecord, nowUtc);
        }

        if (!visitsToMark.isEmpty()) {
            transactionOperations.executeWithoutResult(status -> {
                for (MedicalVisit visit : visitsToMark) {
                    visit.markReminderSent(nowUtc);
                    medicalVisitRepository.save(visit);
                }
            });
        }

        LOGGER.info(
                "Daily regulatory reminder job finished for date={} ({}): medicalVisits={}, docAlerts={}, notifications={}, emailsSent={}",
                todayLocal,
                reminderZone.getId(),
                visitRemindersSent,
                documentExpiryAlertsSent,
                publishResult.notificationsCreated(),
                publishResult.emailsSent());
        return new ReminderRunSummary(
                visitRemindersSent,
                documentExpiryAlertsSent,
                publishResult.notificationsCreated(),
                publishResult.emailsSent());
    }

    private List<VisitCandidate> collectVisitCandidates(
            Instant nowUtc, Optional<NotificationPolicySnapshot> visitPolicyOpt) {
        if (!isPolicyActive(visitPolicyOpt)) {
            return List.of();
        }
        NotificationPolicySnapshot policy = visitPolicyOpt.get();
        int maxVisitDays =
                policy.leadDays().stream().mapToInt(Integer::intValue).max().orElse(0);
        if (maxVisitDays <= 0) {
            return List.of();
        }
        Instant toUtc = nowUtc.plus(maxVisitDays, ChronoUnit.DAYS);
        List<MedicalVisit> upcomingVisits = medicalVisitRepository.findUpcomingOpenVisits(nowUtc, toUtc);
        List<VisitCandidate> candidates = new ArrayList<>();
        for (MedicalVisit visit : upcomingVisits) {
            double totalDays =
                    Duration.between(nowUtc, visit.getScheduledAtUtc()).toSeconds() / 86400.0;
            Optional<Integer> thresholdOpt =
                    policy.leadDays().stream().filter(d -> totalDays <= d).min(Integer::compareTo);
            if (thresholdOpt.isEmpty()) {
                continue;
            }
            int threshold = thresholdOpt.get();
            ReminderDispatchKey key = new ReminderDispatchKey(
                    NotificationEventTypes.MEDICAL_VISIT_REMINDER,
                    "MedicalVisit",
                    visit.getId(),
                    threshold,
                    visit.getScheduledAtUtc());
            candidates.add(new VisitCandidate(visit, threshold, key));
        }
        return candidates;
    }

    private List<DocCandidate> collectDocCandidates(
            LocalDate todayLocal,
            Optional<NotificationPolicySnapshot> rqthPolicyOpt,
            Optional<NotificationPolicySnapshot> permitPolicyOpt) {
        int maxRqth = isPolicyActive(rqthPolicyOpt)
                ? rqthPolicyOpt.get().leadDays().stream()
                        .mapToInt(Integer::intValue)
                        .max()
                        .orElse(0)
                : 0;
        int maxPermit = isPolicyActive(permitPolicyOpt)
                ? permitPolicyOpt.get().leadDays().stream()
                        .mapToInt(Integer::intValue)
                        .max()
                        .orElse(0)
                : 0;
        int maxDocDays = Math.max(maxRqth, maxPermit);
        if (maxDocDays <= 0) {
            return List.of();
        }

        List<ExpiringDocumentItem> expiringDocs =
                expiringDocumentsPort.findExpiringDocuments(todayLocal, todayLocal.plusDays(maxDocDays));
        List<DocCandidate> candidates = new ArrayList<>();
        for (ExpiringDocumentItem doc : expiringDocs) {
            boolean isPermit = "RESIDENT_PERMIT".equalsIgnoreCase(doc.documentType());
            Optional<NotificationPolicySnapshot> policyOpt = isPermit ? permitPolicyOpt : rqthPolicyOpt;
            if (!isPolicyActive(policyOpt)) {
                continue;
            }
            NotificationPolicySnapshot policy = policyOpt.get();
            long daysRemaining = ChronoUnit.DAYS.between(todayLocal, doc.expiryDate());
            if (daysRemaining < 0) {
                continue;
            }
            Optional<Integer> thresholdOpt =
                    policy.leadDays().stream().filter(d -> daysRemaining <= d).min(Integer::compareTo);
            if (thresholdOpt.isEmpty()) {
                continue;
            }
            int threshold = thresholdOpt.get();
            String referenceEntity = isPermit ? "ResidentPermit" : "RqthCertificate";
            Instant targetDateUtc =
                    doc.expiryDate().atStartOfDay(ZoneOffset.UTC).toInstant();
            ReminderDispatchKey key = new ReminderDispatchKey(
                    policy.eventType(), referenceEntity, doc.documentId(), threshold, targetDateUtc);
            candidates.add(new DocCandidate(doc, policy, (int) daysRemaining, threshold, key));
        }
        return candidates;
    }

    private static boolean isPolicyActive(Optional<NotificationPolicySnapshot> policyOpt) {
        if (policyOpt.isEmpty()) {
            return false;
        }
        NotificationPolicySnapshot p = policyOpt.get();
        return p.enabled()
                && !p.leadDays().isEmpty()
                && (p.inAppEnabled() || p.emailEnabled())
                && (p.notifySubjectEmployee() || !p.targetRoleCodes().isEmpty());
    }

    private record VisitCandidate(MedicalVisit visit, int threshold, ReminderDispatchKey key) {}

    private record DocCandidate(
            ExpiringDocumentItem doc,
            NotificationPolicySnapshot policy,
            int daysRemaining,
            int threshold,
            ReminderDispatchKey key) {}
}
