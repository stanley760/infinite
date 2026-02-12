package io.adana.infinite.framework.id.impl;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.domain.segment.SegmentAlloc;
import io.adana.infinite.framework.id.exception.DistributedIdException;
import io.adana.infinite.framework.id.repository.SegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.sql.*;

/**
 * JDBC-based segment repository implementation
 * Uses connection from configured JDBC URL
 *
 * @author stanley
 * @version v1.0
 * @description JDBC segment repository implementation
 * @date 2025/04/18 00:13
 */
@Slf4j
@RequiredArgsConstructor
public class JdbcSegmentRepository implements SegmentRepository {

    private static final String ALLOCATE_SQL =
            "UPDATE leaf_alloc SET max_id = max_id + ?, step = ? WHERE biz_tag = ?";
    private static final String SELECT_SQL =
            "SELECT max_id, step FROM leaf_alloc WHERE biz_tag = ?";
    private static final String INSERT_SQL =
            "INSERT INTO leaf_alloc (biz_tag, max_id, step) VALUES (?, ?, ?)";
    private final LeafProperties leafProperties;

    @Override
    public SegmentAlloc allocateSegment(String key, int step) throws Exception {
        Connection conn = getConnection();
        try {
            conn.setAutoCommit(false);

            // First try to update existing record
            PreparedStatement updateStmt = conn.prepareStatement(ALLOCATE_SQL);
            updateStmt.setInt(1, step);
            updateStmt.setInt(2, step);
            updateStmt.setString(3, key);
            int updated = updateStmt.executeUpdate();

            if (updated == 0) {
                // Record doesn't exist, insert new one
                PreparedStatement insertStmt = conn.prepareStatement(INSERT_SQL);
                insertStmt.setString(1, key);
                insertStmt.setLong(2, step);
                insertStmt.setInt(3, step);
                insertStmt.executeUpdate();

                conn.commit();
                log.debug("Inserted new segment for key: {}, step: {}", key, step);
                return SegmentAlloc.builder()
                        .key(key)
                        .maxId((long) step)
                        .step(step)
                        .updateTime(System.currentTimeMillis())
                        .build();
            }

            // Select updated max_id
            PreparedStatement selectStmt = conn.prepareStatement(SELECT_SQL);
            selectStmt.setString(1, key);
            ResultSet rs = selectStmt.executeQuery();

            if (rs.next()) {
                long maxId = rs.getLong("max_id");
                conn.commit();
                log.debug("Allocated segment for key: {}, maxId: {}", key, maxId);
                return SegmentAlloc.builder()
                        .key(key)
                        .maxId(maxId)
                        .step(step)
                        .updateTime(System.currentTimeMillis())
                        .build();
            }

            conn.rollback();
            throw new SQLException("Failed to allocate segment for key: " + key);

        } catch (SQLException e) {
            throw new ServerException(
                    "Database error allocating segment for key: " + key + ", error: " + e.getMessage(),
                    DistributedIdException.DATABASE_ALLOCATION_FAILED.getCode()
            );
        } finally {
            closeConnection(conn);
        }
    }

    @Override
    public void updateMax(String key, long maxVal) throws Exception {
        Connection conn = getConnection();
        try {
            PreparedStatement stmt = conn.prepareStatement(
                    "UPDATE leaf_alloc SET max_id = ? WHERE biz_tag = ?"
            );
            stmt.setLong(1, maxVal);
            stmt.setString(2, key);
            stmt.executeUpdate();
            conn.commit();
            log.debug("Updated max for key: {}, maxId: {}", key, maxVal);
        } catch (SQLException e) {
            throw new ServerException(
                    "Database error updating max for key: " + key + ", error: " + e.getMessage(),
                    DistributedIdException.DATABASE_ALLOCATION_FAILED.getCode()
            );
        } finally {
            closeConnection(conn);
        }
    }

    @Override
    public long getMax(String key) throws Exception {
        Connection conn = getConnection();
        try {
            PreparedStatement stmt = conn.prepareStatement(SELECT_SQL);
            stmt.setString(1, key);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                long maxId = rs.getLong("max_id");
                log.debug("Got max for key: {}, maxId: {}", key, maxId);
                return maxId;
            }
            log.debug("No segment found for key: {}", key);
            return 0;
        } catch (SQLException e) {
            throw new ServerException(
                    "Database error getting max for key: " + key + ", error: " + e.getMessage(),
                    DistributedIdException.DATABASE_ALLOCATION_FAILED.getCode()
            );
        } finally {
            closeConnection(conn);
        }
    }

    /**
     * Get database connection from configured properties
     */
    private Connection getConnection() throws SQLException {
        String url = leafProperties.getUrl();
        String username = leafProperties.getUsername();
        String password = leafProperties.getPassword();

        if (url == null || username == null || password == null) {
            throw new ServerException(
                    "Database connection properties not configured. Please set leaf.jdbc.url, leaf.jdbc.username, leaf.jdbc.password",
                    DistributedIdException.DATABASE_ALLOCATION_FAILED.getCode()
            );
        }

        try {
            return DriverManager.getConnection(url, username, password);
        } catch (SQLException e) {
            throw new ServerException(
                    "Failed to connect to database: " + url + ", error: " + e.getMessage(),
                    DistributedIdException.DATABASE_ALLOCATION_FAILED.getCode()
            );
        }
    }

    /**
     * Close connection safely
     */
    private void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                log.warn("Error closing database connection: {}", e.getMessage());
            }
        }
    }
}
