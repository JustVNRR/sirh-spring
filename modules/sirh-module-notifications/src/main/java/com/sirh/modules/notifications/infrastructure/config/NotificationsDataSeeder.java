package com.sirh.modules.notifications.infrastructure.config;

import com.sirh.buildingblocks.application.ports.NotificationEventTypes;
import com.sirh.modules.notifications.application.ports.NotificationPolicyRepository;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.domain.NotificationPolicy;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

@Order(25)
public class NotificationsDataSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationsDataSeeder.class);

    private final NotificationPolicyRepository policyRepository;
    private final boolean enabled;

    public NotificationsDataSeeder(NotificationPolicyRepository policyRepository, boolean enabled) {
        this.policyRepository = policyRepository;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        Set<String> existingEventTypes = policyRepository.findAll().stream()
                .map(p -> p.getEventType().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<NotificationPolicy> defaults = List.of(
                NotificationPolicy.create(
                        NotificationEventTypes.MEDICAL_VISIT_REMINDER,
                        NotificationCategory.MEDICAL_VISIT_REMINDER,
                        "Rappel de visite médicale",
                        true,
                        true,
                        true,
                        List.of(5),
                        true,
                        List.of(),
                        true,
                        true),
                NotificationPolicy.create(
                        NotificationEventTypes.RQTH_EXPIRY_ALERT,
                        NotificationCategory.DOCUMENT_EXPIRY_ALERT,
                        "Alerte d'expiration attestation RQTH",
                        true,
                        true,
                        true,
                        List.of(30, 7),
                        true,
                        List.of("HR"),
                        true,
                        true),
                NotificationPolicy.create(
                        NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                        NotificationCategory.DOCUMENT_EXPIRY_ALERT,
                        "Alerte d'expiration titre de séjour",
                        true,
                        true,
                        true,
                        List.of(30, 7),
                        true,
                        List.of("HR"),
                        true,
                        true),
                NotificationPolicy.create(
                        NotificationEventTypes.RSE_IDEA_STATUS_CHANGED,
                        NotificationCategory.RSE_UPDATE,
                        "Mise à jour d'une idée RSE",
                        true,
                        true,
                        false,
                        List.of(),
                        true,
                        List.of(),
                        false,
                        true));

        List<NotificationPolicy> missing = defaults.stream()
                .filter(p -> !existingEventTypes.contains(p.getEventType().toLowerCase(Locale.ROOT)))
                .toList();

        if (!missing.isEmpty()) {
            policyRepository.saveAll(missing);
            LOGGER.info("Seeded {} default notification policies.", missing.size());
        }
    }
}
