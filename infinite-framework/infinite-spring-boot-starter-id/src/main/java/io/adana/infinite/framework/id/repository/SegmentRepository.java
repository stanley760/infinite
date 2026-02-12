package io.adana.infinite.framework.id.repository;

import io.adana.infinite.framework.id.domain.segment.SegmentAlloc;

/**
 * Repository for segment allocation from database
 * Follows DDD pattern like UserRepository
 *
 * @author stanley
 * @version v1.0
 * @description segment repository interface
 * @date 2025/04/18 00:12
 */
public interface SegmentRepository {

    /**
     * Allocate a new segment from database
     * Updates existing record or inserts new one if not exists
     *
     * @param key  business key (e.g., "user", "order")
     * @param step step size for the segment
     * @return SegmentAlloc with max allocated value
     * @throws Exception if database operation fails
     */
    SegmentAlloc allocateSegment(String key, int step) throws Exception;

    /**
     * Update segment allocation in database
     *
     * @param key  business key
     * @param maxVal new max value
     * @throws Exception if database operation fails
     */
    void updateMax(String key, long maxVal) throws Exception;

    /**
     * Get current max allocated for a key
     *
     * @param key  business key
     * @return current max value, or 0 if not exists
     * @throws Exception if database operation fails
     */
    long getMax(String key) throws Exception;
}
