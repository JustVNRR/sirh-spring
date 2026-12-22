package com.sirh.modules.notifications.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.modules.notifications.application.dto.NotificationPolicyDtos.NotificationPolicyDto;
import com.sirh.modules.notifications.application.dto.NotificationPolicyDtos.UpdateNotificationPolicyRequest;
import com.sirh.modules.notifications.application.ports.NotificationPolicyRepository;
import com.sirh.modules.notifications.domain.NotificationErrors;
import com.sirh.modules.notifications.domain.NotificationPolicy;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class NotificationPolicyService {

    public static final String PERM_MANAGE = "notifications:manage";
    private static final int MIN_LEAD_DAYS = 1;
    private static final int MAX_LEAD_DAYS = 365;

    private final NotificationPolicyRepository policyRepository;
    private final IdentityUserProvisioningService identityProvisioning;

    public NotificationPolicyService(
            NotificationPolicyRepository policyRepository, IdentityUserProvisioningService identityProvisioning) {
        this.policyRepository = Objects.requireNonNull(policyRepository, "policyRepository must not be null");
        this.identityProvisioning =
                Objects.requireNonNull(identityProvisioning, "identityProvisioning must not be null");
    }

    @Transactional(readOnly = true)
    public List<NotificationPolicyDto> listAll() {
        return policyRepository.findAll().stream()
                .sorted(Comparator.comparing(NotificationPolicy::getEventType, String.CASE_INSENSITIVE_ORDER))
                .map(NotificationPolicyService::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public NotificationPolicyDto getByEventType(String eventType) {
        NotificationPolicy policy = findByEventTypeOrThrow(eventType);
        return toDto(policy);
    }

    @Transactional
    public NotificationPolicyDto update(String eventType, UpdateNotificationPolicyRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        NotificationPolicy policy = findByEventTypeOrThrow(eventType);
        validateRowVersion(request.rowVersion(), policy.getVersion());

        List<Integer> leadDays = validateAndNormalizeLeadDays(policy, request.leadDays());
        List<String> rawRoleCodes = validateAndExtractRoleCodes(policy, request.targetRoleCodes());

        if (request.isEnabled()) {
            if (!request.inAppEnabled() && !request.emailEnabled()) {
                throw new DomainException(
                        NotificationErrors.policyValidation(
                                "notification_policies.channel_required",
                                "At least one delivery channel (inAppEnabled or emailEnabled) must be active when the policy is enabled."));
            }
            if (!request.notifySubjectEmployee() && rawRoleCodes.isEmpty()) {
                throw new DomainException(
                        NotificationErrors.policyValidation(
                                "notification_policies.recipient_required",
                                "At least one recipient (notifySubjectEmployee or targetRoleCodes) must be configured when the policy is enabled."));
            }
            if (policy.isSupportsLeadDays() && leadDays.isEmpty()) {
                throw new DomainException(NotificationErrors.policyValidation(
                        "notification_policies.lead_days_required",
                        "At least one leadDays threshold is required when '" + policy.getEventType()
                                + "' is enabled."));
            }
        }

        List<String> resolvedRoleCodes =
                rawRoleCodes.isEmpty() ? List.of() : identityProvisioning.resolveRoleCodes(rawRoleCodes);

        policy.update(
                request.isEnabled(),
                request.inAppEnabled(),
                request.emailEnabled(),
                leadDays,
                request.notifySubjectEmployee(),
                resolvedRoleCodes);

        return toDto(policyRepository.save(policy));
    }

    private NotificationPolicy findByEventTypeOrThrow(String eventType) {
        if (eventType == null || eventType.isBlank()) {
            throw new DomainException(NotificationErrors.policyNotFound(""));
        }
        String trimmed = eventType.trim();
        return policyRepository
                .findByEventType(trimmed)
                .orElseThrow(() -> new DomainException(NotificationErrors.policyNotFound(trimmed)));
    }

    private static List<Integer> validateAndNormalizeLeadDays(NotificationPolicy policy, List<Integer> rawLeadDays) {
        List<Integer> items = rawLeadDays == null ? List.of() : rawLeadDays;
        if (!policy.isSupportsLeadDays() && !items.isEmpty()) {
            throw new DomainException(NotificationErrors.policyValidation(
                    "notification_policies.lead_days_not_supported",
                    "Notification policy '" + policy.getEventType() + "' does not support leadDays."));
        }
        for (Integer day : items) {
            if (day == null || day < MIN_LEAD_DAYS || day > MAX_LEAD_DAYS) {
                throw new DomainException(NotificationErrors.policyValidation(
                        "notification_policies.invalid_lead_days",
                        "Each leadDays threshold must be between " + MIN_LEAD_DAYS + " and " + MAX_LEAD_DAYS
                                + " days."));
            }
        }
        return items.stream().distinct().sorted(Comparator.reverseOrder()).toList();
    }

    private static List<String> validateAndExtractRoleCodes(
            NotificationPolicy policy, List<String> rawTargetRoleCodes) {
        if (rawTargetRoleCodes == null || rawTargetRoleCodes.isEmpty()) {
            return List.of();
        }
        for (String roleCode : rawTargetRoleCodes) {
            if (roleCode == null || roleCode.isBlank()) {
                throw new DomainException(NotificationErrors.policyValidation(
                        "notification_policies.invalid_target_role", "Target role codes cannot contain empty values."));
            }
        }
        List<String> normalized = rawTargetRoleCodes.stream()
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .distinct()
                .sorted()
                .toList();
        if (!policy.isSupportsTargetRoles() && !normalized.isEmpty()) {
            throw new DomainException(NotificationErrors.policyValidation(
                    "notification_policies.target_roles_not_supported",
                    "Notification policy '" + policy.getEventType() + "' does not support targetRoleCodes."));
        }
        return normalized;
    }

    private static void validateRowVersion(String requestedRowVersion, long currentVersion) {
        if (requestedRowVersion == null || requestedRowVersion.isBlank()) {
            return;
        }
        long parsed;
        try {
            parsed = Long.parseLong(requestedRowVersion.trim());
        } catch (NumberFormatException ex) {
            throw new DomainException(NotificationErrors.invalidRowVersion());
        }
        if (parsed < 0) {
            throw new DomainException(NotificationErrors.invalidRowVersion());
        }
        if (parsed != currentVersion) {
            throw new DomainException(NotificationErrors.policyVersionConflict());
        }
    }

    private static NotificationPolicyDto toDto(NotificationPolicy policy) {
        return new NotificationPolicyDto(
                policy.getEventType(),
                policy.getCategory(),
                policy.getDisplayName(),
                policy.isEnabled(),
                policy.isInAppEnabled(),
                policy.isEmailEnabled(),
                policy.getLeadDays(),
                policy.isNotifySubjectEmployee(),
                policy.getTargetRoleCodes(),
                policy.isSupportsLeadDays(),
                policy.isSupportsTargetRoles(),
                policy.getUpdatedAtUtc(),
                String.valueOf(policy.getVersion()));
    }
}
