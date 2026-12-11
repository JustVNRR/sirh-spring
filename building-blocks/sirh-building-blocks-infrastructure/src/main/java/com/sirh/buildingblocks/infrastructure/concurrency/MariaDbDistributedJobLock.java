package com.sirh.buildingblocks.infrastructure.concurrency;

import com.sirh.buildingblocks.application.DistributedJobLock;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MariaDbDistributedJobLock implements DistributedJobLock {

    private static final Logger LOGGER = LoggerFactory.getLogger(MariaDbDistributedJobLock.class);
    private static final int MAX_LOCK_NAME_LENGTH = 64;

    private final DataSource dataSource;

    public MariaDbDistributedJobLock(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public Optional<LockHandle> tryAcquire(String resourceName) {
        if (resourceName == null || resourceName.isBlank()) {
            throw new IllegalArgumentException("resourceName must not be blank");
        }
        String normalized = resourceName.trim();
        if (normalized.length() > MAX_LOCK_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "MariaDB GET_LOCK resourceName length must not exceed " + MAX_LOCK_NAME_LENGTH + " characters");
        }

        Connection connection = null;
        try {
            connection = dataSource.getConnection();
            boolean acquired = false;
            try (PreparedStatement stmt = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
                stmt.setString(1, normalized);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        acquired = rs.getInt(1) == 1;
                    }
                }
            }
            if (!acquired) {
                LOGGER.debug("Distributed lock '{}' was not acquired.", normalized);
                closeQuietly(connection);
                return Optional.empty();
            }
            return Optional.of(new MariaDbLockHandle(connection, normalized));
        } catch (SQLException ex) {
            closeQuietly(connection);
            throw new IllegalStateException("Failed to acquire MariaDB distributed lock '" + normalized + "'", ex);
        } catch (RuntimeException ex) {
            closeQuietly(connection);
            throw ex;
        }
    }

    private static void closeQuietly(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ex) {
                LOGGER.warn("Failed to close JDBC connection after distributed lock attempt: {}", ex.getMessage());
            }
        }
    }

    private static final class MariaDbLockHandle implements LockHandle {

        private final Connection connection;
        private final String resourceName;
        private final AtomicBoolean closed = new AtomicBoolean(false);

        private MariaDbLockHandle(Connection connection, String resourceName) {
            this.connection = connection;
            this.resourceName = resourceName;
        }

        @Override
        public void close() {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            try {
                if (!connection.isClosed()) {
                    try (PreparedStatement stmt = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                        stmt.setString(1, resourceName);
                        stmt.executeQuery().close();
                    }
                }
            } catch (SQLException ex) {
                LOGGER.warn("Failed to explicitly release distributed lock '{}': {}", resourceName, ex.getMessage());
            } finally {
                closeQuietly(connection);
            }
        }
    }
}
