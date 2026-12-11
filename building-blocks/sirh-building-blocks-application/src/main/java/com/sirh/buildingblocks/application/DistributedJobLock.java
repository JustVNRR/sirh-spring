package com.sirh.buildingblocks.application;

import java.util.Optional;

public interface DistributedJobLock {

    Optional<LockHandle> tryAcquire(String resourceName);

    interface LockHandle extends AutoCloseable {
        @Override
        void close();
    }
}
