package com.sirh.modules.notifications.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.NotificationEventTypes;
import com.sirh.modules.notifications.application.dto.NotificationPolicyDtos.NotificationPolicyDto;
import com.sirh.modules.notifications.application.dto.NotificationPolicyDtos.UpdateNotificationPolicyRequest;
import com.sirh.modules.notifications.application.ports.NotificationPolicyRepository;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.domain.NotificationPolicy;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationPolicyTest {

    @Test
    void domainNormalizesLeadDaysDescendingAndRoleCodesUppercaseSorted() {
        NotificationPolicy policy = NotificationPolicy.create(
                NotificationEventTypes.RQTH_EXPIRY_ALERT,
                NotificationCategory.DOCUMENT_EXPIRY_ALERT,
                "Alerte RQTH",
                true,
                true,
                true,
                List.of(7, 60, 30, 30),
                true,
                List.of("hr", "ADMIN", "hr"),
                true,
                true);

        assertThat(policy.getLeadDays()).containsExactly(60, 30, 7);
        assertThat(policy.getTargetRoleCodes()).containsExactly("ADMIN", "HR");
    }

    @Test
    void serviceEnforcesChannelRecipientLeadDaysRoleAndConcurrencyValidations() {
        NotificationPolicyRepository repo = mock(NotificationPolicyRepository.class);
        IdentityUserProvisioningService identity = mock(IdentityUserProvisioningService.class);
        NotificationPolicyService service = new NotificationPolicyService(repo, identity);

        NotificationPolicy permitPolicy = NotificationPolicy.reconstitute(
                UUID.randomUUID(),
                NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                NotificationCategory.DOCUMENT_EXPIRY_ALERT,
                "Alerte titre de séjour",
                true,
                true,
                true,
                "30,7",
                true,
                "HR",
                true,
                true,
                Instant.parse("2026-12-01T00:00:00Z"),
                "system",
                Instant.parse("2026-12-01T00:00:00Z"),
                "system",
                2L);

        NotificationPolicy rsePolicy = NotificationPolicy.create(
                NotificationEventTypes.RSE_IDEA_STATUS_CHANGED,
                NotificationCategory.RSE_UPDATE,
                "Idée RSE",
                true,
                true,
                false,
                List.of(),
                true,
                List.of(),
                false,
                true);

        when(repo.findByEventType(NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT))
                .thenReturn(Optional.of(permitPolicy));
        when(repo.findByEventType(NotificationEventTypes.RSE_IDEA_STATUS_CHANGED))
                .thenReturn(Optional.of(rsePolicy));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(identity.resolveRoleCodes(List.of("ADMIN", "HR"))).thenReturn(List.of("ADMIN", "HR"));

        // Malformed rowVersion -> 400
        assertThatThrownBy(() -> service.update(
                        NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                        new UpdateNotificationPolicyRequest(true, true, true, List.of(30), true, List.of("HR"), "abc")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("rowVersion");

        // Stale rowVersion -> 409
        assertThatThrownBy(() -> service.update(
                        NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                        new UpdateNotificationPolicyRequest(true, true, true, List.of(30), true, List.of("HR"), "1")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("concurrently");

        // No channel when enabled -> 400
        assertThatThrownBy(() -> service.update(
                        NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                        new UpdateNotificationPolicyRequest(true, false, false, List.of(30), true, List.of("HR"), "2")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("delivery channel");

        // No recipient when enabled -> 400
        assertThatThrownBy(() -> service.update(
                        NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                        new UpdateNotificationPolicyRequest(true, true, true, List.of(30), false, List.of(), "2")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("recipient");

        // Out-of-bounds leadDays -> 400
        assertThatThrownBy(() -> service.update(
                        NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                        new UpdateNotificationPolicyRequest(true, true, true, List.of(366), true, List.of("HR"), "2")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("between 1 and 365");

        // Blank role -> 400
        assertThatThrownBy(() -> service.update(
                        NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                        new UpdateNotificationPolicyRequest(true, true, true, List.of(30), true, List.of("  "), "2")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("empty values");

        // leadDays rejected when supportsLeadDays = false -> 400
        assertThatThrownBy(() -> service.update(
                        NotificationEventTypes.RSE_IDEA_STATUS_CHANGED,
                        new UpdateNotificationPolicyRequest(true, true, false, List.of(5), true, List.of(), "0")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("does not support leadDays");

        // Valid update normalizes leadDays and targetRoleCodes
        NotificationPolicyDto updated = service.update(
                NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                new UpdateNotificationPolicyRequest(
                        true, false, true, List.of(7, 60, 30, 30), true, List.of("hr", "admin"), "2"));

        assertThat(updated.inAppEnabled()).isFalse();
        assertThat(updated.emailEnabled()).isTrue();
        assertThat(updated.leadDays()).containsExactly(60, 30, 7);
        assertThat(updated.targetRoleCodes()).containsExactly("ADMIN", "HR");
        assertThat(updated.rowVersion()).isEqualTo("2");
    }
}
