package com.sirh.modules.notifications.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.notifications.application.dto.NotificationDtos.NotificationDto;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.domain.Notification;
import com.sirh.modules.notifications.domain.NotificationCategory;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    @Test
    void enforcesAbacSelfIsolationAndMapsDto() {
        NotificationRepository repo = mock(NotificationRepository.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T08:00:00Z"), ZoneOffset.UTC);
        NotificationService service = new NotificationService(repo, fixedClock);

        UUID ownerId = UUID.randomUUID();
        UUID intruderId = UUID.randomUUID();
        UUID refId = UUID.randomUUID();
        Notification notif = Notification.create(
                ownerId,
                NotificationCategory.MEDICAL_VISIT_REMINDER,
                "MedicalVisit",
                refId,
                "Rappel",
                "Visite demain",
                "owner@nova.fr",
                true);
        when(repo.findById(notif.getId())).thenReturn(Optional.of(notif));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(repo.findPagedByRecipient(ownerId, false, null, PagedRequest.of(1, 20)))
                .thenReturn(PagedResult.of(List.of(notif), 1, 20, 1));

        CurrentUser intruder = new CurrentUser(
                UUID.randomUUID(), intruderId, "other@nova.fr", Set.of("EMPLOYEE"), Set.of("notifications:write:self"));
        assertThatThrownBy(() -> service.markAsRead(intruder, notif.getId()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("own notifications");

        CurrentUser owner = new CurrentUser(
                UUID.randomUUID(),
                ownerId,
                "owner@nova.fr",
                Set.of("EMPLOYEE"),
                Set.of("notifications:read:self", "notifications:write:self"));

        PagedResult<NotificationDto> listed = service.listMine(owner, false, null, PagedRequest.of(1, 20));
        assertThat(listed.items()).hasSize(1);
        NotificationDto dto = listed.items().get(0);
        assertThat(dto.recipientEmployeeId()).isEqualTo(ownerId);
        assertThat(dto.category()).isEqualTo(NotificationCategory.MEDICAL_VISIT_REMINDER);
        assertThat(dto.referenceEntity()).isEqualTo("MedicalVisit");
        assertThat(dto.referenceId()).isEqualTo(refId);
        assertThat(dto.subject()).isEqualTo("Rappel");
        assertThat(dto.content()).isEqualTo("Visite demain");
        assertThat(dto.isRead()).isFalse();
        assertThat(dto.emailSent()).isFalse();

        service.markAsRead(owner, notif.getId());
        assertThat(notif.isRead()).isTrue();
        assertThat(notif.getReadAtUtc()).isEqualTo(fixedClock.instant());

        service.markAllAsRead(owner);
        verify(repo).markAllAsReadByRecipient(ownerId, fixedClock.instant());

        // Email-only notifications (isVisibleInApp = false) behave as 404 on direct mutations
        Notification emailOnly = Notification.create(
                ownerId,
                NotificationCategory.DOCUMENT_EXPIRY_ALERT,
                "RqthCertificate",
                refId,
                "Email only",
                "Hidden from inbox",
                "owner@nova.fr",
                true,
                false);
        when(repo.findById(emailOnly.getId())).thenReturn(Optional.of(emailOnly));
        assertThatThrownBy(() -> service.markAsRead(owner, emailOnly.getId()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Notification not found");
        assertThatThrownBy(() -> service.delete(owner, emailOnly.getId()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Notification not found");
    }
}
