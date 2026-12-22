package com.sirh.modules.notifications.domain;

import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

public final class ReminderDispatch {

    private final UUID id;
    private final String eventType;
    private final String referenceEntity;
    private final UUID referenceId;
    private final int thresholdDays;
    private final Instant targetDateUtc;
    private final Instant dispatchedAtUtc;

    private ReminderDispatch(
            UUID id,
            String eventType,
            String referenceEntity,
            UUID referenceId,
            int thresholdDays,
            Instant targetDateUtc,
            Instant dispatchedAtUtc) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.eventType = requireNonBlank(eventType, "eventType");
        this.referenceEntity = requireNonBlank(referenceEntity, "referenceEntity");
        this.referenceId = Objects.requireNonNull(referenceId, "referenceId must not be null");
        this.thresholdDays = thresholdDays;
        this.targetDateUtc = Objects.requireNonNull(targetDateUtc, "targetDateUtc must not be null")
                .truncatedTo(ChronoUnit.MICROS);
        this.dispatchedAtUtc = Objects.requireNonNull(dispatchedAtUtc, "dispatchedAtUtc must not be null")
                .truncatedTo(ChronoUnit.MICROS);
    }

    public static ReminderDispatch create(
            String eventType,
            String referenceEntity,
            UUID referenceId,
            int thresholdDays,
            Instant targetDateUtc,
            Instant dispatchedAtUtc) {
        return new ReminderDispatch(
                UuidV7Generator.nextId(),
                eventType,
                referenceEntity,
                referenceId,
                thresholdDays,
                targetDateUtc,
                dispatchedAtUtc);
    }

    public UUID getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public String getReferenceEntity() {
        return referenceEntity;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public int getThresholdDays() {
        return thresholdDays;
    }

    public Instant getTargetDateUtc() {
        return targetDateUtc;
    }

    public Instant getDispatchedAtUtc() {
        return dispatchedAtUtc;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
