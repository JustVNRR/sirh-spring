package com.sirh.buildingblocks.domain;

import java.time.Instant;
import java.util.UUID;

public interface DomainEvent {
    UUID eventId();

    Instant occurredAtUtc();
}
