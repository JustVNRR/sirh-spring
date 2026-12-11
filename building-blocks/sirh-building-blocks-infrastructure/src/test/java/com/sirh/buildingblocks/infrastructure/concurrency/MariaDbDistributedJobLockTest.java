package com.sirh.buildingblocks.infrastructure.concurrency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.DistributedJobLock;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

class MariaDbDistributedJobLockTest {

    @Test
    void tryAcquireReturnsHandleAndReleasesLockIdempotentlyOnClose() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement getStmt = mock(PreparedStatement.class);
        PreparedStatement releaseStmt = mock(PreparedStatement.class);
        ResultSet getRs = mock(ResultSet.class);
        ResultSet releaseRs = mock(ResultSet.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement("SELECT GET_LOCK(?, 0)")).thenReturn(getStmt);
        when(connection.prepareStatement("SELECT RELEASE_LOCK(?)")).thenReturn(releaseStmt);
        when(getStmt.executeQuery()).thenReturn(getRs);
        when(getRs.next()).thenReturn(true);
        when(getRs.getInt(1)).thenReturn(1);
        when(connection.isClosed()).thenReturn(false);
        when(releaseStmt.executeQuery()).thenReturn(releaseRs);

        MariaDbDistributedJobLock lock = new MariaDbDistributedJobLock(dataSource);
        Optional<DistributedJobLock.LockHandle> handleOpt = lock.tryAcquire("sirh:health:daily-reminders");

        assertThat(handleOpt).isPresent();
        handleOpt.get().close();
        handleOpt.get().close();

        verify(getStmt).setString(1, "sirh:health:daily-reminders");
        verify(releaseStmt, times(1)).setString(1, "sirh:health:daily-reminders");
        verify(connection, times(1)).close();
    }

    @Test
    void tryAcquireReturnsEmptyAndClosesConnectionWhenLockIsHeldElsewhere() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement getStmt = mock(PreparedStatement.class);
        ResultSet getRs = mock(ResultSet.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(getStmt);
        when(getStmt.executeQuery()).thenReturn(getRs);
        when(getRs.next()).thenReturn(true);
        when(getRs.getInt(1)).thenReturn(0);

        MariaDbDistributedJobLock lock = new MariaDbDistributedJobLock(dataSource);
        Optional<DistributedJobLock.LockHandle> handleOpt = lock.tryAcquire("sirh:notifications:email-retry");

        assertThat(handleOpt).isEmpty();
        verify(connection).close();
    }

    @Test
    void tryAcquireValidatesLockNameLengthAndBlank() {
        MariaDbDistributedJobLock lock = new MariaDbDistributedJobLock(mock(DataSource.class));
        assertThatThrownBy(() -> lock.tryAcquire("  ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> lock.tryAcquire("a".repeat(65))).isInstanceOf(IllegalArgumentException.class);
    }
}
