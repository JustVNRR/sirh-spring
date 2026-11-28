package com.sirh.buildingblocks.domain;

import com.github.f4b6a3.uuid.UuidCreator;
import java.util.UUID;

/**
 * Generates RFC 9562 time-ordered UUIDv7 identifiers for optimal B-Tree index locality in MariaDB.
 */
public final class UuidV7Generator {

    private UuidV7Generator() {}

    public static UUID nextId() {
        return UuidCreator.getTimeOrderedEpoch();
    }
}
