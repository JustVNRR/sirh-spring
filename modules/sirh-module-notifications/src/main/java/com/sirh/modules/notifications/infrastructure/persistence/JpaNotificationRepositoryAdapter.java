package com.sirh.modules.notifications.infrastructure.persistence;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.domain.Notification;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.infrastructure.persistence.entity.NotificationJpaEntity;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

public class JpaNotificationRepositoryAdapter implements NotificationRepository {

    private final SpringDataNotificationRepository springRepo;

    public JpaNotificationRepositoryAdapter(SpringDataNotificationRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<Notification> findById(UUID id) {
        return springRepo.findById(id).map(JpaNotificationRepositoryAdapter::toDomain);
    }

    @Override
    public PagedResult<Notification> findPagedByRecipient(
            UUID recipientEmployeeId, Boolean isRead, NotificationCategory category, PagedRequest pageRequest) {
        Page<NotificationJpaEntity> page = springRepo.findPagedByRecipient(
                recipientEmployeeId, isRead, category, PageRequest.of(pageRequest.page() - 1, pageRequest.pageSize()));
        List<Notification> items = page.getContent().stream()
                .map(JpaNotificationRepositoryAdapter::toDomain)
                .toList();
        return PagedResult.of(items, pageRequest.page(), pageRequest.pageSize(), page.getTotalElements());
    }

    @Override
    public long countUnreadByRecipient(UUID recipientEmployeeId) {
        return springRepo.countByRecipientEmployeeIdAndVisibleInAppTrueAndReadFalse(recipientEmployeeId);
    }

    @Override
    public void markAllAsReadByRecipient(UUID recipientEmployeeId, Instant readAtUtc) {
        springRepo.markAllAsReadByRecipient(recipientEmployeeId, readAtUtc);
    }

    @Override
    public List<Notification> findEmailsForRetry(int maxAttempts, int batchSize, Instant stalePendingBeforeUtc) {
        return springRepo.findEmailsForRetry(maxAttempts, stalePendingBeforeUtc, PageRequest.of(0, batchSize)).stream()
                .map(JpaNotificationRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public Notification save(Notification notification) {
        NotificationJpaEntity entity = springRepo.findById(notification.getId()).orElseGet(NotificationJpaEntity::new);
        applyToEntity(notification, entity);
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public List<Notification> saveAll(Collection<Notification> notifications) {
        if (notifications.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = notifications.stream().map(Notification::getId).toList();
        Map<UUID, NotificationJpaEntity> existingById = springRepo.findAllById(ids).stream()
                .collect(Collectors.toMap(NotificationJpaEntity::getId, Function.identity()));

        List<NotificationJpaEntity> entities = new ArrayList<>(notifications.size());
        for (Notification notification : notifications) {
            NotificationJpaEntity entity = existingById.getOrDefault(notification.getId(), new NotificationJpaEntity());
            applyToEntity(notification, entity);
            entities.add(entity);
        }

        return springRepo.saveAllAndFlush(entities).stream()
                .map(JpaNotificationRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static void applyToEntity(Notification n, NotificationJpaEntity entity) {
        entity.setId(n.getId());
        entity.setRecipientEmployeeId(n.getRecipientEmployeeId());
        entity.setCategory(n.getCategory());
        entity.setReferenceEntity(n.getReferenceEntity());
        entity.setReferenceId(n.getReferenceId());
        entity.setSubject(n.getSubject());
        entity.setContent(n.getContent());
        entity.setRead(n.isRead());
        entity.setReadAtUtc(n.getReadAtUtc());
        entity.setVisibleInApp(n.isVisibleInApp());
        entity.setEmailSent(n.isEmailSent());
        entity.setRecipientEmail(n.getRecipientEmail());
        entity.setEmailStatus(n.getEmailStatus());
        entity.setEmailAttemptCount(n.getEmailAttemptCount());
        entity.setEmailLastError(n.getEmailLastError());
        entity.setEmailSentAtUtc(n.getEmailSentAtUtc());
    }

    private static Notification toDomain(NotificationJpaEntity e) {
        return Notification.reconstitute(
                e.getId(),
                e.getRecipientEmployeeId(),
                e.getCategory(),
                e.getReferenceEntity(),
                e.getReferenceId(),
                e.getSubject(),
                e.getContent(),
                e.isRead(),
                e.getReadAtUtc(),
                e.isVisibleInApp(),
                e.isEmailSent(),
                e.getRecipientEmail(),
                e.getEmailStatus(),
                e.getEmailAttemptCount(),
                e.getEmailLastError(),
                e.getEmailSentAtUtc(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
