package com.sirh.modules.notifications.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.notifications.application.dto.NotificationDtos.NotificationDto;
import com.sirh.modules.notifications.application.dto.NotificationDtos.UnreadCountDto;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.domain.Notification;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.domain.NotificationErrors;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class NotificationService {

    public static final String PERM_READ_SELF = "notifications:read:self";
    public static final String PERM_WRITE_SELF = "notifications:write:self";

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    public NotificationService(NotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PagedResult<NotificationDto> listMine(
            CurrentUser actor, Boolean isRead, NotificationCategory category, PagedRequest pageRequest) {
        if (actor.employeeId() == null) {
            return PagedResult.of(List.of(), pageRequest.page(), pageRequest.pageSize(), 0);
        }
        PagedResult<Notification> page =
                notificationRepository.findPagedByRecipient(actor.employeeId(), isRead, category, pageRequest);
        List<NotificationDto> mapped =
                page.items().stream().map(NotificationService::toDto).toList();
        return PagedResult.of(mapped, page.page(), page.pageSize(), page.totalCount());
    }

    @Transactional(readOnly = true)
    public UnreadCountDto countUnread(CurrentUser actor) {
        if (actor.employeeId() == null) {
            return new UnreadCountDto(0L);
        }
        return new UnreadCountDto(notificationRepository.countUnreadByRecipient(actor.employeeId()));
    }

    @Transactional
    public void markAsRead(CurrentUser actor, UUID id) {
        Notification notification = findOwnedOrThrow(actor, id);
        if (!notification.isRead()) {
            notification.markAsRead(clock.instant());
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void markAllAsRead(CurrentUser actor) {
        if (actor.employeeId() == null) {
            return;
        }
        notificationRepository.markAllAsReadByRecipient(actor.employeeId(), clock.instant());
    }

    @Transactional
    public void delete(CurrentUser actor, UUID id) {
        findOwnedOrThrow(actor, id);
        notificationRepository.deleteById(id);
    }

    private Notification findOwnedOrThrow(CurrentUser actor, UUID id) {
        Notification notification = notificationRepository
                .findById(id)
                .filter(Notification::isVisibleInApp)
                .orElseThrow(() -> new DomainException(NotificationErrors.notificationNotFound()));
        if (actor.employeeId() == null || !actor.employeeId().equals(notification.getRecipientEmployeeId())) {
            throw new DomainException(NotificationErrors.notificationForbidden());
        }
        return notification;
    }

    private static NotificationDto toDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getRecipientEmployeeId(),
                n.getCategory(),
                n.getReferenceEntity(),
                n.getReferenceId(),
                n.getSubject(),
                n.getContent(),
                n.isRead(),
                n.getReadAtUtc(),
                n.isEmailSent(),
                n.getCreatedAtUtc());
    }
}
