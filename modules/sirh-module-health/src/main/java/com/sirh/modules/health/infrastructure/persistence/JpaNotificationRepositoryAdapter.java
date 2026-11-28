package com.sirh.modules.health.infrastructure.persistence;

import com.sirh.modules.health.application.ports.NotificationRepository;
import com.sirh.modules.health.domain.Notification;
import com.sirh.modules.health.infrastructure.persistence.entity.NotificationJpaEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
    public List<Notification> findByEmployeeId(UUID employeeId) {
        return springRepo.findByEmployeeId(employeeId).stream()
                .map(JpaNotificationRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public long countUnreadByEmployeeId(UUID employeeId) {
        return springRepo.countByEmployeeIdAndReadFalse(employeeId);
    }

    @Override
    public void markAllAsReadByEmployeeId(UUID employeeId, Instant readAtUtc) {
        springRepo.markAllAsReadByEmployeeId(employeeId, readAtUtc);
    }

    @Override
    public Notification save(Notification n) {
        NotificationJpaEntity entity =
                springRepo.findById(n.getId()).orElseGet(NotificationJpaEntity::new);
        entity.setId(n.getId());
        entity.setEmployeeId(n.getEmployeeId());
        entity.setCategory(n.getCategory());
        entity.setTitle(n.getTitle());
        entity.setMessage(n.getMessage());
        entity.setReferenceId(n.getReferenceId());
        entity.setRead(n.isRead());
        entity.setReadAtUtc(n.getReadAtUtc());
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static Notification toDomain(NotificationJpaEntity e) {
        return Notification.reconstitute(
                e.getId(),
                e.getEmployeeId(),
                e.getCategory(),
                e.getTitle(),
                e.getMessage(),
                e.getReferenceId(),
                e.isRead(),
                e.getReadAtUtc(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
