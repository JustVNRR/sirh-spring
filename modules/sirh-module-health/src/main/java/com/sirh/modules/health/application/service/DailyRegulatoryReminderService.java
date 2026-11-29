package com.sirh.modules.health.application.service;

import com.sirh.buildingblocks.application.EmailMessage;
import com.sirh.buildingblocks.application.EmailService;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort.ExpiringDocumentItem;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup.EmployeeSummary;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService.UserRecipient;
import com.sirh.modules.health.application.dto.HealthDtos.DailyReminderSummary;
import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.domain.MedicalVisit;
import com.sirh.modules.health.domain.NotificationCategory;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

public class DailyRegulatoryReminderService {

    public static final ZoneId PARIS_ZONE = ZoneId.of("Europe/Paris");
    private static final Set<String> HR_ROLES = Set.of("HR", "ADMIN", "SUPER_ADMIN");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(PARIS_ZONE);
    private static final Logger LOGGER = LoggerFactory.getLogger(DailyRegulatoryReminderService.class);

    private final MedicalVisitRepository medicalVisitRepository;
    private final NotificationService notificationService;
    private final ExpiringDocumentsPort expiringDocumentsPort;
    private final HumanResourcesLookup humanResourcesLookup;
    private final IdentityUserProvisioningService identityProvisioning;
    private final EmailService emailService;
    private final Clock clock;

    public DailyRegulatoryReminderService(
            MedicalVisitRepository medicalVisitRepository,
            NotificationService notificationService,
            ExpiringDocumentsPort expiringDocumentsPort,
            HumanResourcesLookup humanResourcesLookup,
            IdentityUserProvisioningService identityProvisioning,
            EmailService emailService,
            Clock clock) {
        this.medicalVisitRepository = medicalVisitRepository;
        this.notificationService = notificationService;
        this.expiringDocumentsPort = expiringDocumentsPort;
        this.humanResourcesLookup = humanResourcesLookup;
        this.identityProvisioning = identityProvisioning;
        this.emailService = emailService;
        this.clock = clock;
    }

    @Transactional
    public DailyReminderSummary runDailyChecks() {
        Instant nowUtc = clock.instant();
        LocalDate todayParis = LocalDate.now(clock.withZone(PARIS_ZONE));

        int visitCount = processUpcomingMedicalVisits(todayParis, nowUtc);
        int[] docCounts = processExpiringDocuments(todayParis, nowUtc);

        LOGGER.info(
                "Daily regulatory reminder job finished for date={}: medicalVisits={}, docJ30={}, docJ7={}",
                todayParis,
                visitCount,
                docCounts[0],
                docCounts[1]);
        return new DailyReminderSummary(visitCount, docCounts[0], docCounts[1]);
    }

    private int processUpcomingMedicalVisits(LocalDate todayParis, Instant nowUtc) {
        Instant fromUtc = todayParis.atStartOfDay(PARIS_ZONE).toInstant();
        Instant toUtc = todayParis.plusDays(6).atStartOfDay(PARIS_ZONE).toInstant();

        List<MedicalVisit> visits = medicalVisitRepository.findUpcomingUnreminded(fromUtc, toUtc);
        int sent = 0;
        for (MedicalVisit visit : visits) {
            Optional<EmployeeSummary> employeeOpt = humanResourcesLookup.findEmployeeById(visit.getEmployeeId());
            String formattedDate = DATE_TIME_FMT.format(visit.getScheduledAtUtc());
            String locationPart = visit.getLocation() != null ? " (" + visit.getLocation() + ")" : "";
            String title = "Rappel : visite médicale prévue le " + formattedDate;
            String message = "Votre visite médicale (" + visit.getVisitType().name() + ") est planifiée le "
                    + formattedDate + locationPart + ".";

            notificationService.createNotification(
                    visit.getEmployeeId(), NotificationCategory.MEDICAL_VISIT_REMINDER, title, message, visit.getId());

            employeeOpt.ifPresent(emp -> sendEmailSafely(
                    emp.professionalEmail(),
                    title,
                    "<p>Bonjour " + escapeHtml(emp.firstName()) + ",</p><p>" + escapeHtml(message) + "</p>",
                    "Bonjour " + emp.firstName() + ",\n\n" + message));

            visit.markReminderSent(nowUtc);
            medicalVisitRepository.save(visit);
            sent++;
        }
        return sent;
    }

    private int[] processExpiringDocuments(LocalDate todayParis, Instant nowUtc) {
        List<ExpiringDocumentItem> expiring =
                expiringDocumentsPort.findExpiringDocuments(todayParis, todayParis.plusDays(30));
        if (expiring.isEmpty()) {
            return new int[] {0, 0};
        }
        List<UserRecipient> hrRecipients = identityProvisioning.findActiveRecipientsByRoleCodes(HR_ROLES);

        int j30Count = 0;
        int j7Count = 0;

        for (ExpiringDocumentItem item : expiring) {
            long daysRemaining = ChronoUnit.DAYS.between(todayParis, item.expiryDate());
            if (daysRemaining < 0 || daysRemaining > 30) {
                continue;
            }
            if (daysRemaining <= 7 && item.reminder7SentAt() == null) {
                dispatchDocumentExpiryAlert(item, 7, hrRecipients);
                expiringDocumentsPort.markExpiryReminder7Sent(item.documentId(), nowUtc);
                j7Count++;
            } else if (daysRemaining > 7 && item.reminder30SentAt() == null) {
                dispatchDocumentExpiryAlert(item, 30, hrRecipients);
                expiringDocumentsPort.markExpiryReminder30Sent(item.documentId(), nowUtc);
                j30Count++;
            }
        }
        return new int[] {j30Count, j7Count};
    }

    private void dispatchDocumentExpiryAlert(
            ExpiringDocumentItem item, int horizonDays, List<UserRecipient> hrRecipients) {
        boolean isRqth = "RQTH_CERTIFICATE".equals(item.documentType());
        NotificationCategory category =
                isRqth ? NotificationCategory.RQTH_EXPIRY : NotificationCategory.RESIDENT_PERMIT_EXPIRY;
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

        notificationService.createNotification(item.employeeId(), category, subject, empMessage, item.documentId());
        notifiedEmployees.add(item.employeeId());

        empOpt.ifPresent(emp -> {
            if (emp.professionalEmail() != null
                    && emailedAddresses.add(emp.professionalEmail().toLowerCase(java.util.Locale.ROOT))) {
                sendEmailSafely(
                        emp.professionalEmail(),
                        subject,
                        "<p>Bonjour " + escapeHtml(emp.firstName()) + ",</p><p>" + escapeHtml(empMessage) + "</p>",
                        "Bonjour " + emp.firstName() + ",\n\n" + empMessage);
            }
        });

        for (UserRecipient hr : hrRecipients) {
            if (hr.employeeId() != null && notifiedEmployees.add(hr.employeeId())) {
                notificationService.createNotification(
                        hr.employeeId(), category, subject, hrMessage, item.documentId());
            }
            if (hr.email() != null && emailedAddresses.add(hr.email().toLowerCase(java.util.Locale.ROOT))) {
                sendEmailSafely(
                        hr.email(),
                        subject,
                        "<p>Alerte RH :</p><p>" + escapeHtml(hrMessage) + "</p>",
                        "Alerte RH :\n\n" + hrMessage);
            }
        }
    }

    private void sendEmailSafely(String to, String subject, String htmlBody, String textBody) {
        if (to == null || to.isBlank()) {
            return;
        }
        try {
            emailService.send(new EmailMessage(to, subject, htmlBody, textBody));
        } catch (RuntimeException ex) {
            LOGGER.warn("Failed to deliver reminder email to {}: {}", to, ex.getMessage());
        }
    }

    private static String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
