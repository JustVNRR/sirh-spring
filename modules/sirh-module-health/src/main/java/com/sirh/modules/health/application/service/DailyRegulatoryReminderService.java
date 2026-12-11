package com.sirh.modules.health.application.service;

import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort.ExpiringDocumentItem;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup.EmployeeSummary;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService.UserRecipient;
import com.sirh.buildingblocks.application.ports.NotificationCategories;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.NotificationPublishResult;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishNotificationItem;
import com.sirh.modules.health.application.dto.HealthDtos.DailyReminderSummary;
import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.domain.MedicalVisit;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionOperations;

public class DailyRegulatoryReminderService {

    public static final ZoneId PARIS_ZONE = ZoneId.of("Europe/Paris");
    private static final Set<String> HR_ROLES = Set.of("HR", "ADMIN", "SUPER_ADMIN");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Logger LOGGER = LoggerFactory.getLogger(DailyRegulatoryReminderService.class);

    private final MedicalVisitRepository medicalVisitRepository;
    private final NotificationPublisher notificationPublisher;
    private final ExpiringDocumentsPort expiringDocumentsPort;
    private final HumanResourcesLookup humanResourcesLookup;
    private final IdentityUserProvisioningService identityProvisioning;
    private final Clock clock;
    private final ZoneId reminderZone;
    private final TransactionOperations transactionOperations;

    public DailyRegulatoryReminderService(
            MedicalVisitRepository medicalVisitRepository,
            NotificationPublisher notificationPublisher,
            ExpiringDocumentsPort expiringDocumentsPort,
            HumanResourcesLookup humanResourcesLookup,
            IdentityUserProvisioningService identityProvisioning,
            Clock clock) {
        this(
                medicalVisitRepository,
                notificationPublisher,
                expiringDocumentsPort,
                humanResourcesLookup,
                identityProvisioning,
                clock,
                PARIS_ZONE,
                TransactionOperations.withoutTransaction());
    }

    public DailyRegulatoryReminderService(
            MedicalVisitRepository medicalVisitRepository,
            NotificationPublisher notificationPublisher,
            ExpiringDocumentsPort expiringDocumentsPort,
            HumanResourcesLookup humanResourcesLookup,
            IdentityUserProvisioningService identityProvisioning,
            Clock clock,
            ZoneId reminderZone,
            TransactionOperations transactionOperations) {
        this.medicalVisitRepository = medicalVisitRepository;
        this.notificationPublisher = notificationPublisher;
        this.expiringDocumentsPort = expiringDocumentsPort;
        this.humanResourcesLookup = humanResourcesLookup;
        this.identityProvisioning = identityProvisioning;
        this.clock = clock;
        this.reminderZone = reminderZone != null ? reminderZone : PARIS_ZONE;
        this.transactionOperations =
                transactionOperations != null ? transactionOperations : TransactionOperations.withoutTransaction();
    }

    public DailyReminderSummary runDailyChecks() {
        Instant nowUtc = clock.instant();
        LocalDate todayLocal = LocalDate.now(clock.withZone(reminderZone));

        List<PublishNotificationItem> itemsToPublish = new ArrayList<>();
        List<MedicalVisit> visitsToMark = collectUpcomingMedicalVisits(todayLocal, itemsToPublish);
        DocumentExpiryPlan docPlan = collectExpiringDocuments(todayLocal, itemsToPublish);

        NotificationPublishResult publishResult = itemsToPublish.isEmpty()
                ? new NotificationPublishResult(0, 0)
                : notificationPublisher.publishBatch(itemsToPublish);

        if (!visitsToMark.isEmpty()
                || !docPlan.j30DocIds().isEmpty()
                || !docPlan.j7DocIds().isEmpty()) {
            transactionOperations.executeWithoutResult(status -> {
                for (MedicalVisit visit : visitsToMark) {
                    visit.markReminderSent(nowUtc);
                    medicalVisitRepository.save(visit);
                }
                for (UUID docId : docPlan.j30DocIds()) {
                    expiringDocumentsPort.markExpiryReminder30Sent(docId, nowUtc);
                }
                for (UUID docId : docPlan.j7DocIds()) {
                    expiringDocumentsPort.markExpiryReminder7Sent(docId, nowUtc);
                }
            });
        }

        LOGGER.info(
                "Daily regulatory reminder job finished for date={} ({}): medicalVisits={}, docJ30={}, docJ7={}, notifications={}, emailsSent={}",
                todayLocal,
                reminderZone.getId(),
                visitsToMark.size(),
                docPlan.j30DocIds().size(),
                docPlan.j7DocIds().size(),
                publishResult.notificationsCreated(),
                publishResult.emailsSent());
        return new DailyReminderSummary(
                visitsToMark.size(),
                docPlan.j30DocIds().size(),
                docPlan.j7DocIds().size(),
                publishResult.notificationsCreated(),
                publishResult.emailsSent());
    }

    private List<MedicalVisit> collectUpcomingMedicalVisits(
            LocalDate todayLocal, List<PublishNotificationItem> itemsToPublish) {
        Instant fromUtc = todayLocal.atStartOfDay(reminderZone).toInstant();
        Instant toUtc = todayLocal.plusDays(6).atStartOfDay(reminderZone).toInstant();
        DateTimeFormatter localDateTimeFmt =
                DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm").withZone(reminderZone);

        List<MedicalVisit> visits = medicalVisitRepository.findUpcomingUnreminded(fromUtc, toUtc);
        List<MedicalVisit> visitsToMark = new ArrayList<>();
        for (MedicalVisit visit : visits) {
            Optional<EmployeeSummary> employeeOpt = humanResourcesLookup.findEmployeeById(visit.getEmployeeId());
            if (employeeOpt.isPresent() && !employeeOpt.get().active()) {
                continue;
            }
            String formattedDateTime = localDateTimeFmt.format(visit.getScheduledAtUtc());
            String formattedDate = DATE_FMT.format(visit.getScheduledAtUtc().atZone(reminderZone));
            String locationPart =
                    visit.getLocation() != null && !visit.getLocation().isBlank()
                            ? " (" + visit.getLocation().trim() + ")"
                            : "";
            String title = "Rappel : visite médicale prévue le " + formattedDate;
            String greeting = employeeOpt
                    .map(emp -> "Bonjour " + emp.firstName() + ", votre")
                    .orElse("Votre");
            String message = greeting
                    + " visite médicale ("
                    + visit.getVisitType().name()
                    + ") est planifiée le "
                    + formattedDateTime
                    + locationPart
                    + ".";
            String recipientEmail =
                    employeeOpt.map(EmployeeSummary::professionalEmail).orElse(null);

            itemsToPublish.add(new PublishNotificationItem(
                    visit.getEmployeeId(),
                    NotificationCategories.MEDICAL_VISIT_REMINDER,
                    "MedicalVisit",
                    visit.getId(),
                    title,
                    message,
                    recipientEmail,
                    recipientEmail != null && !recipientEmail.isBlank()));
            visitsToMark.add(visit);
        }
        return visitsToMark;
    }

    private DocumentExpiryPlan collectExpiringDocuments(
            LocalDate todayLocal, List<PublishNotificationItem> itemsToPublish) {
        List<ExpiringDocumentItem> expiring =
                expiringDocumentsPort.findExpiringDocuments(todayLocal, todayLocal.plusDays(30));
        if (expiring.isEmpty()) {
            return new DocumentExpiryPlan(List.of(), List.of());
        }
        List<UserRecipient> hrRecipients = identityProvisioning.findActiveRecipientsByRoleCodes(HR_ROLES);
        List<UUID> j30DocIds = new ArrayList<>();
        List<UUID> j7DocIds = new ArrayList<>();

        for (ExpiringDocumentItem item : expiring) {
            long daysRemaining = ChronoUnit.DAYS.between(todayLocal, item.expiryDate());
            if (daysRemaining < 0 || daysRemaining > 30) {
                continue;
            }
            if (daysRemaining <= 7 && item.reminder7SentAt() == null) {
                addDocumentExpiryItems(item, 7, hrRecipients, itemsToPublish);
                j7DocIds.add(item.documentId());
            } else if (daysRemaining > 7 && item.reminder30SentAt() == null) {
                addDocumentExpiryItems(item, 30, hrRecipients, itemsToPublish);
                j30DocIds.add(item.documentId());
            }
        }
        return new DocumentExpiryPlan(j30DocIds, j7DocIds);
    }

    private void addDocumentExpiryItems(
            ExpiringDocumentItem item,
            int horizonDays,
            List<UserRecipient> hrRecipients,
            List<PublishNotificationItem> itemsToPublish) {
        boolean isRqth = "RQTH_CERTIFICATE".equals(item.documentType());
        String referenceEntity = isRqth ? "RqthCertificate" : "ResidentPermit";
        String label = isRqth ? "Certificat RQTH" : "Titre de séjour";
        String expiryFormatted = DATE_FMT.format(item.expiryDate());

        Optional<EmployeeSummary> empOpt = humanResourcesLookup.findEmployeeById(item.employeeId());
        String empName = empOpt.map(e -> e.firstName() + " " + e.lastName()).orElse("Salarié");

        String subject = "Alerte échéance J-" + horizonDays + " : " + label + " (" + expiryFormatted + ")";
        String empMessage = "Votre document \"" + item.title() + "\" (" + label + ") expire le " + expiryFormatted
                + ". Merci d'anticiper son renouvellement.";
        String hrMessage = "Le document \"" + item.title() + "\" (" + label + ") de " + empName + " expire le "
                + expiryFormatted + " (échéance J-" + horizonDays + ").";

        Set<UUID> notifiedEmployees = new HashSet<>();
        Set<String> emailedAddresses = new HashSet<>();

        String empEmail = empOpt.map(EmployeeSummary::professionalEmail)
                .filter(email -> !email.isBlank())
                .filter(email -> emailedAddresses.add(email.toLowerCase(Locale.ROOT)))
                .orElse(null);

        itemsToPublish.add(new PublishNotificationItem(
                item.employeeId(),
                NotificationCategories.DOCUMENT_EXPIRY_ALERT,
                referenceEntity,
                item.documentId(),
                subject,
                empMessage,
                empEmail,
                empEmail != null));
        notifiedEmployees.add(item.employeeId());

        for (UserRecipient hr : hrRecipients) {
            if (hr.employeeId() != null && notifiedEmployees.add(hr.employeeId())) {
                String hrEmail = hr.email() != null
                                && !hr.email().isBlank()
                                && emailedAddresses.add(hr.email().toLowerCase(Locale.ROOT))
                        ? hr.email()
                        : null;
                itemsToPublish.add(new PublishNotificationItem(
                        hr.employeeId(),
                        NotificationCategories.DOCUMENT_EXPIRY_ALERT,
                        referenceEntity,
                        item.documentId(),
                        subject,
                        hrMessage,
                        hrEmail,
                        hrEmail != null));
            }
        }
    }

    private record DocumentExpiryPlan(List<UUID> j30DocIds, List<UUID> j7DocIds) {}
}
