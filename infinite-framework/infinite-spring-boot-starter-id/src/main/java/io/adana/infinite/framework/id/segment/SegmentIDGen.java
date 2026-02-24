package io.adana.infinite.framework.id.segment;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.domain.segment.Segment;
import io.adana.infinite.framework.id.domain.segment.SegmentAlloc;
import io.adana.infinite.framework.id.domain.segment.SegmentBuffer;
import io.adana.infinite.framework.id.exception.DistributedIdException;
import io.adana.infinite.framework.id.exception.SegmentOverflowException;
import io.adana.infinite.framework.id.repository.SegmentRepository;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.Lock;

/**
 * Segment ID Generator - manages multiple segment buffers
 * Follows Meituan Leaf's double-buffer pattern
 *
 * <p>Key features:
 * <ul>
 * <li>Caches segment buffers per key for performance</li>
 * <li>Pre-fetches next segment when current reaches 90% threshold</li>
 * <li>Thread-safe ID generation with ReadWriteLock</li>
 * <li>Background async segment updates</li>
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
    private final double threshold = 0.9; // 90% threshold for pre-fetch

    // Cache of segment buffers per key
    private final Map<String, SegmentBuffer> cache = new ConcurrentHashMap<>();

    // Executor for async segment pre-fetch
    private final ExecutorService executor = Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors()
    );

    public SegmentIDGen(SegmentRepository segmentRepository) {
        this.segmentRepository = segmentRepository;
    }

    /**
     * Get next ID for a key
     *
     * @param key business key (e.g., "user", "order")
     * @return generated ID
     * @throws SegmentOverflowException if segment buffer is exhausted
     * @throws DistributedIdException   if database allocation fails
     */
    public long getNextId(String key) {
        SegmentBuffer buffer = getSegmentBuffer(key);

        while (true) {
            Lock rLock = buffer.rLock();
            try {
                rLock.lock();

                Segment current = buffer.getCurrent();
                
                // Check if we need to prepare next segment (before incrementing)
                if (buffer.isNextSegmentRequired() && !buffer.getThreadRunning().get()) {
                    executor.submit(() -> updateNextSegment(buffer));
                }

                // Get next ID
                long id = current.getValue().incrementAndGet();

                // Check if current segment is exhausted
                if (id > current.getMax()) {
                    // Need to switch to next segment
                    rLock.unlock();
                    
                    Lock wLock = buffer.wLock();
                    try {
                        wLock.lock();
                        
                        // Double check after acquiring write lock
                        if (buffer.getCurrent().getValue().get() > buffer.getCurrent().getMax()) {
                            if (buffer.isNextReady()) {
                                buffer.switchToNextSegment();
                                log.info("Switched to next segment for key: {}", key);
                                continue; // Retry with next segment
                            } else {
                                throw new SegmentOverflowException(
                                        "Segment buffer exhausted for key: " + key + ", next segment not ready"
                                );
                            }
                        }
                        // Another thread already switched, retry
                        continue;
                        
                    } finally {
                        wLock.unlock();
                    }
                }

                return id;

            } finally {
                if (rLock != null) {
                    try {
                        rLock.unlock();
                    } catch (IllegalMonitorStateException ignored) {
                        // Lock already released
                    }
                }
            }
        }
    }

    /**
     * Get or create segment buffer for a key
     *
     * @param key business key
     * @return segment buffer
     */
    private SegmentBuffer getSegmentBuffer(String key) {
        return cache.computeIfAbsent(key, k -> {
            SegmentBuffer buffer = new SegmentBuffer();
            buffer.setKey(k);
            buffer.setStep(defaultStepSize);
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
        Lock wLock = buffer.wLock();
        try {
            wLock.lock();

            String key = buffer.getKey();
            int step = buffer.getStep();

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
            log.error("Failed to initialize segment buffer for key: {}", buffer.getKey(), e);
            throw new ServerException(
                    "Failed to initialize segment: " + e.getMessage(),
                    DistributedIdException.DATABASE_ALLOCATION_FAILED.getCode()
            );
        } finally {
            wLock.unlock();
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

        try {
            // Double check if next is already ready
            if (buffer.isNextReady()) {
                return;
            }

            String key = buffer.getKey();
            int step = buffer.getStep();

            // Allocate next segment from database
            SegmentAlloc alloc = segmentRepository.allocateSegment(key, step);

            Lock wLock = buffer.wLock();
            try {
                wLock.lock();

                Segment next = buffer.getSegments()[buffer.nextPos()];
                long maxId = alloc.getMaxId();
                long currentVal = maxId - step;

                next.setValue(new java.util.concurrent.atomic.AtomicLong(currentVal));
                next.setMax(maxId);
                next.setStep(step);

                buffer.setNextReady(true);

                log.info("Updated next segment for key: {}, maxId: {}", key, maxId);

            } finally {
                wLock.unlock();
            }

        } catch (Exception e) {
            log.error("Failed to update next segment for key: {}", buffer.getKey(), e);
        } finally {
            buffer.getThreadRunning().set(false);
        }
    }

    /**
     * Shutdown executor service
     */
    public void shutdown() {
        executor.shutdown();
    }
}
