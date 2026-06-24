package io.adana.infinite.framework.id.segment;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.domain.segment.Segment;
import io.adana.infinite.framework.id.domain.segment.SegmentAlloc;
import io.adana.infinite.framework.id.domain.segment.SegmentBuffer;
import io.adana.infinite.framework.id.exception.DistributedIdException;
import io.adana.infinite.framework.id.exception.SegmentOverflowException;
import io.adana.infinite.framework.id.repository.SegmentRepository;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.extern.slf4j.Slf4j;

/**
 * Segment ID Generator - manages multiple segment buffers Follows Meituan Leaf's double-buffer
 * pattern
 *
 * <p>Key features:
 *
 * <ul>
 *   <li>Caches segment buffers per key for performance
 *   <li>Pre-fetches next segment when current reaches 90% threshold
 *   <li>Thread-safe ID generation with synchronized per-key locking
 *   <li>Background async segment updates
 * </ul>
 *
 * @author stanley
 * @version v1.0
 * @description segment ID generator
 * @date 2025/04/18 00:14
 */
@Slf4j
public class SegmentIDGen {

    private final SegmentRepository segmentRepository;
    private final int defaultStepSize = 1000;
    // 90% threshold for pre-fetch
    private final double threshold = 0.9;

    // Cache of segment buffers per key
    private final Map<String, SegmentBuffer> cache = new ConcurrentHashMap<>();

    // Executor for async segment pre-fetch
    private final ExecutorService executor =
            Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

    public SegmentIDGen(SegmentRepository segmentRepository) {
        this.segmentRepository = segmentRepository;
    }

    /**
     * Get next ID for a key
     *
     * @param key business key (e.g., "user", "order")
     * @return generated ID
     * @throws SegmentOverflowException if segment buffer is exhausted
     */
    public long getNextId(String key) {
        SegmentBuffer buffer = getSegmentBuffer(key);

        while (true) {
            synchronized (buffer.getLock()) {
                Segment current = buffer.getCurrent();

                // Check if we need to prepare next segment (before incrementing)
                if (buffer.isNextSegmentRequired() && !buffer.getThreadRunning().get()) {
                    executor.submit(() -> updateNextSegment(buffer));
                }

                // Get next ID
                long id = current.getValue().incrementAndGet();

                // Check if current segment is exhausted
                if (id > current.getMax()) {
                    if (buffer.isNextReady()) {
                        // Next segment is ready, switch immediately
                        buffer.switchToNextSegment();
                        log.info("Switched to next segment for key: {}", key);
                    } else {
                        // Next segment not ready - load synchronously (blocking)
                        // This is the fallback when async pre-fetch didn't complete in time
                        log.info(
                                "Segment exhausted for key: {}, loading next segment synchronously",
                                key);
                        boolean success = loadNextSegmentSync(buffer);
                        if (!success) {
                            throw new SegmentOverflowException(
                                    "Segment buffer exhausted for key: "
                                            + key
                                            + ", failed to load next segment");
                        }
                        buffer.switchToNextSegment();
                        log.info("Switched to next segment (sync loaded) for key: {}", key);
                    }
                    continue; // Retry with next segment
                }

                return id;
            }
        }
    }

    /**
     * Synchronously load the next segment (fallback when async pre-fetch is too slow)
     *
     * @param buffer segment buffer
     * @return true if loaded successfully
     */
    private boolean loadNextSegmentSync(SegmentBuffer buffer) {
        String key = buffer.getKey();
        int step = buffer.getStep();
        try {
            allocateSegmentByDb(buffer, key, step);
            return true;
        } catch (Exception e) {
            log.error("Failed to load next segment synchronously for key: {}", key, e);
            return false;
        }
    }

    /**
     * Get or create segment buffer for a key
     *
     * @param key business key
     * @return segment buffer
     */
    private SegmentBuffer getSegmentBuffer(String key) {
        return cache.computeIfAbsent(
                key,
                k -> {
                    SegmentBuffer buffer = new SegmentBuffer();
                    buffer.setKey(k);
                    buffer.setStep(defaultStepSize);
                    buffer.setThreshold(threshold);
                    initializeSegment(buffer);
                    return buffer;
                });
    }

    /**
     * Initialize segment buffer with first segment
     *
     * @param buffer segment buffer to initialize
     */
    private void initializeSegment(SegmentBuffer buffer) {
        synchronized (buffer.getLock()) {
            String key = buffer.getKey();
            int step = buffer.getStep();

            try {
                // Allocate from database
                SegmentAlloc alloc = segmentRepository.allocateSegment(key, step);

                Segment current = buffer.getCurrent();
                long maxId = alloc.getMaxId();
                long currentVal = maxId - step;

                current.setValue(new java.util.concurrent.atomic.AtomicLong(currentVal));
                current.setMax(maxId);
                current.setStep(step);

                buffer.setInitOk(true);

                // Start async update for next segment
                executor.submit(() -> updateNextSegment(buffer));

                log.info("Initialized segment buffer for key: {}, maxId: {}", key, maxId);

            } catch (Exception e) {
                log.error("Failed to initialize segment buffer for key: {}", key, e);
                throw new ServerException(
                        "Failed to initialize segment: " + e.getMessage(),
                        DistributedIdException.DATABASE_ALLOCATION_FAILED.getCode());
            }
        }
    }

    /**
     * Update next segment in background
     *
     * @param buffer segment buffer to update
     */
    private void updateNextSegment(SegmentBuffer buffer) {
        // Use threadRunning flag to prevent duplicate updates
        if (!buffer.getThreadRunning().compareAndSet(false, true)) {
            return; // Another thread is already updating
        }
        String key = buffer.getKey();
        int step = buffer.getStep();
        synchronized (buffer.getLock()) {
            try {
                // Double check if next is already ready
                if (buffer.isNextReady()) {
                    buffer.getThreadRunning().set(false);
                    return;
                }
                // Allocate next segment from database
                allocateSegmentByDb(buffer, key, step);

                // Reset threadRunning inside synchronized block so waiting threads
                // can immediately trigger a new update if needed
                buffer.getThreadRunning().set(false);

            } catch (Exception e) {
                log.error("Failed to update next segment for key: {}", key, e);
                buffer.getThreadRunning().set(false);
            }
        }
    }

    private void allocateSegmentByDb(SegmentBuffer buffer, String key, int step) throws Exception {
        SegmentAlloc alloc = segmentRepository.allocateSegment(key, step);
        Segment next = buffer.getSegments()[buffer.nextPos()];
        long maxId = alloc.getMaxId();
        long currentVal = maxId - step;

        next.setValue(new java.util.concurrent.atomic.AtomicLong(currentVal));
        next.setMax(maxId);
        next.setStep(step);

        buffer.setNextReady(true);

        log.info("Updated next segment for key: {}, maxId: {}", key, maxId);
    }

    /** Shutdown executor service */
    public void shutdown() {
        executor.shutdown();
    }
}
