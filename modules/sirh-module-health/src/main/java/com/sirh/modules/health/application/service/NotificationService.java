package com.sirh.modules.health.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.health.application.dto.HealthDtos.NotificationResponse;
import com.sirh.modules.health.application.dto.HealthDtos.UnreadCountResponse;
import com.sirh.modules.health.application.ports.NotificationRepository;
import com.sirh.modules.health.domain.HealthErrors;
import com.sirh.modules.health.domain.Notification;
import com.sirh.modules.health.domain.NotificationCategory;
import java.time.Clock;
import java.util.Comparator;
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
    public PagedResult<NotificationResponse> listMine(
            CurrentUser actor, Boolean isRead, NotificationCategory category, PagedRequest pageRequest) {
        if (actor.employeeId() == null) {
            return PagedResult.of(List.of(), pageRequest.page(), pageRequest.pageSize(), 0);
        }
        List<NotificationResponse> items = notificationRepository.findByEmployeeId(actor.employeeId()).stream()
                .filter(n -> isRead == null || n.isRead() == isRead)
                .filter(n -> category == null || n.getCategory() == category)
                .sorted(Comparator.comparing(
                                Notification::getCreatedAtUtc, Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .map(NotificationService::toResponse)
                .toList();
        int total = items.size();
        int from = Math.min((pageRequest.page() - 1) * pageRequest.pageSize(), total);
        int to = Math.min(from + pageRequest.pageSize(), total);
        return PagedResult.of(items.subList(from, to), pageRequest.page(), pageRequest.pageSize(), total);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse countUnread(CurrentUser actor) {
        if (actor.employeeId() == null) {
            return new UnreadCountResponse(0L);
        }
        return new UnreadCountResponse(notificationRepository.countUnreadByEmployeeId(actor.employeeId()));
    }

    @Transactional
    public void markAsRead(CurrentUser actor, UUID id) {
        Notification notification = findOwnedOrThrow(actor, id);
        notification.markAsRead(clock.instant());
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(CurrentUser actor) {
        if (actor.employeeId() == null) {
            return;
        }
        notificationRepository.markAllAsReadByEmployeeId(actor.employeeId(), clock.instant());
    }

    @Transactional
    public void delete(CurrentUser actor, UUID id) {
        findOwnedOrThrow(actor, id);
        notificationRepository.deleteById(id);
    }

    @Transactional
    public Notification createNotification(
            UUID employeeId, NotificationCategory category, String title, String message, UUID referenceId) {
        Notification notification = Notification.create(employeeId, category, title, message, referenceId);
        return notificationRepository.save(notification);
    }

    private Notification findOwnedOrThrow(CurrentUser actor, UUID id) {
        Notification notification = notificationRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(HealthErrors.notificationNotFound()));
        if (actor.employeeId() == null || !actor.employeeId().equals(notification.getEmployeeId())) {
            throw new DomainException(HealthErrors.notificationForbidden());
        }
        return notification;
    }

    private static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getEmployeeId(),
                n.getCategory(),
                n.getTitle(),
                n.getMessage(),
                n.getReferenceId(),
                n.isRead(),
                n.getReadAtUtc(),
                n.getCreatedAtUtc());
    }
}
