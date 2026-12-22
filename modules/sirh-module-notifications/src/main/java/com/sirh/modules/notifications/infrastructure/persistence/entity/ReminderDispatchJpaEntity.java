package com.sirh.modules.notifications.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "reminder_dispatches", catalog = "sirh_notifications")
public class ReminderDispatchJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "reference_entity", nullable = false, length = 100)
    private String referenceEntity;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "reference_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID referenceId;

    @Column(name = "threshold_days", nullable = false)
    private int thresholdDays;

    @Column(name = "target_date_utc", nullable = false)
    private Instant targetDateUtc;

    @Column(name = "dispatched_at_utc", nullable = false)
    private Instant dispatchedAtUtc;

    public ReminderDispatchJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getReferenceEntity() {
        return referenceEntity;
    }

    public void setReferenceEntity(String referenceEntity) {
        this.referenceEntity = referenceEntity;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(UUID referenceId) {
        this.referenceId = referenceId;
    }

    public int getThresholdDays() {
        return thresholdDays;
    }

    public void setThresholdDays(int thresholdDays) {
        this.thresholdDays = thresholdDays;
    }

    public Instant getTargetDateUtc() {
        return targetDateUtc;
    }

    public void setTargetDateUtc(Instant targetDateUtc) {
        this.targetDateUtc = targetDateUtc;
    }

    public Instant getDispatchedAtUtc() {
        return dispatchedAtUtc;
    }

    public void setDispatchedAtUtc(Instant dispatchedAtUtc) {
        this.dispatchedAtUtc = dispatchedAtUtc;
    }
}
