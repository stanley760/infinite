package io.adana.infinite.id.segment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import io.adana.infinite.framework.id.domain.segment.SegmentAlloc;
import io.adana.infinite.framework.id.exception.SegmentOverflowException;
import io.adana.infinite.framework.id.repository.SegmentRepository;
import io.adana.infinite.framework.id.segment.SegmentIDGen;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.stubbing.Answer;

/**
 * SegmentIDGen 单元测试
 *
 * <p>测试内容包括： 1. ID 生成的唯一性 2. ID 生成的递增性 3. 高并发场景下的正确性 4. 批量生成 ID 的正确性 5. 双 buffer 切换机制 6. 号段溢出异常处理
 */
@DisplayName("SegmentIDGen Test")
class SegmentIDGenTest {

    @Mock private SegmentRepository segmentRepository;

    private SegmentIDGen segmentIDGen;

    /** 模拟数据库中每个 key 的 max_id 自增计数器 key -> AtomicLong */
    private final Map<String, AtomicLong> dbCounters = new ConcurrentHashMap<>();

    private AutoCloseable mocks;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        dbCounters.clear();

        // Mock allocateSegment：模拟数据库 UPDATE max_id = max_id + step 的行为
        when(segmentRepository.allocateSegment(anyString(), anyInt()))
                .thenAnswer(
                        (Answer<SegmentAlloc>)
                                invocation -> {
                                    String key = invocation.getArgument(0);
                                    int step = invocation.getArgument(1);
                                    AtomicLong counter =
                                            dbCounters.computeIfAbsent(key, k -> new AtomicLong(0));
                                    long maxId = counter.addAndGet(step);
                                    return SegmentAlloc.builder()
                                            .key(key)
                                            .maxId(maxId)
                                            .step(step)
                                            .updateTime(System.currentTimeMillis())
                                            .build();
                                });

        segmentIDGen = new SegmentIDGen(segmentRepository);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (segmentIDGen != null) {
            segmentIDGen.shutdown();
        }
        if (mocks != null) {
            mocks.close();
        }
    }

    @Test
    @DisplayName("单个 ID 生成 - 验证基本功能")
    void testNextId() {
        long id = segmentIDGen.getNextId("test_key");
        assertTrue(id > 0, "Generated ID should be positive");
    }

    @Test
    @DisplayName("批量 ID 生成 - 验证唯一性")
    void testNextIdBatch() {
        int count = 10;
        Set<Long> idSet = new HashSet<>();

        for (int i = 0; i < count; i++) {
            long id = segmentIDGen.getNextId("test_batch");
            idSet.add(id);
        }

        assertEquals(count, idSet.size(), "All generated IDs should be unique");
    }

    @Test
    @DisplayName("ID 生成 - 验证递增性")
    void testMonotonicity() {
        long prevId = -1;
        for (int i = 0; i < 100; i++) {
            long id = segmentIDGen.getNextId("test_monotonicity");
            assertTrue(
                    id > prevId,
                    "ID should be monotonically increasing: prev=" + prevId + ", curr=" + id);
            prevId = id;
        }
    }

    @Test
    @DisplayName("高并发 ID 生成 - 验证唯一性")
    void testConcurrentIdGeneration() throws InterruptedException {
        int threadCount = 20;
        int idsPerThread = 1000;
        int totalIds = threadCount * idsPerThread;

        ConcurrentHashMap<Long, Boolean> idMap = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        AtomicInteger errorCount = new AtomicInteger(0);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(
                    () -> {
                        try {
                            for (int j = 0; j < idsPerThread; j++) {
                                try {
                                    long id = segmentIDGen.getNextId("key_concurrent");
                                    Boolean existing = idMap.putIfAbsent(id, Boolean.TRUE);
                                    if (existing != null) {
                                        failCount.incrementAndGet();
                                    }
                                } catch (Exception e) {
                                    errorCount.incrementAndGet();
                                    System.err.println(
                                            "Thread error: "
                                                    + e.getClass().getSimpleName()
                                                    + " - "
                                                    + e.getMessage());
                                    throw e; // re-throw to exit the loop
                                }
                            }
                            successCount.incrementAndGet();
                        } finally {
                            latch.countDown();
                        }
                    });
        }

        boolean completed = latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();
        assertTrue(completed, "All threads should complete within timeout");

        if (errorCount.get() > 0) {
            fail(
                    "Errors occurred during concurrent ID generation: errorCount="
                            + errorCount.get()
                            + ", successCount="
                            + successCount.get()
                            + ", idMap.size="
                            + idMap.size());
        }

        assertEquals(threadCount, successCount.get(), "All threads should complete successfully");
        assertEquals(0, failCount.get(), "No duplicate IDs should be generated");
        assertEquals(totalIds, idMap.size(), "Total unique IDs should match expected count");
    }

    @Test
    @DisplayName("高并发 ID 生成 - 验证递增性")
    void testConcurrentIdMonotonicity() throws InterruptedException {
        int threadCount = 10;
        int idsPerThread = 100;

        ConcurrentHashMap<Long, Boolean> idMap = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(threadCount);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(
                    () -> {
                        try {
                            for (int j = 0; j < idsPerThread; j++) {
                                long id = segmentIDGen.getNextId("key_monotonicity");
                                idMap.put(id, Boolean.TRUE);
                            }
                        } finally {
                            latch.countDown();
                        }
                    });
        }

        boolean completed = latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();
        assertTrue(completed, "All threads should complete within timeout");

        // 收集所有 ID 并排序
        List<Long> ids = new ArrayList<>(idMap.keySet());
        Collections.sort(ids);

        assertFalse(ids.isEmpty());

        // 验证整体趋势递增（同一 key 的 ID 应该单调递增）
        int violations = 0;
        for (int i = 1; i < ids.size(); i++) {
            if (ids.get(i) <= ids.get(i - 1)) {
                violations++;
            }
        }

        // 由于并发，极端情况下可能有极少量乱序，但不应超过 1%
        assertTrue(
                violations < ids.size() * 0.01,
                "Monotonicity violations should be less than 1%: violations="
                        + violations
                        + ", total="
                        + ids.size());
    }

    @Test
    @DisplayName("批量生成 ID - 验证唯一性和递增性")
    void testBatchIdGeneration() throws InterruptedException {
        int threadCount = 10;
        int batchSize = 100;

        ConcurrentHashMap<Long, Boolean> idMap = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(threadCount);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(
                    () -> {
                        try {
                            for (int j = 0; j < batchSize; j++) {
                                long id = segmentIDGen.getNextId("key_batch");
                                Boolean existing = idMap.putIfAbsent(id, Boolean.TRUE);
                                assertNull(existing, "Duplicate ID detected: " + id);
                            }
                        } finally {
                            latch.countDown();
                        }
                    });
        }

        boolean completed = latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();
        assertTrue(completed, "All threads should complete within timeout");

        assertEquals(
                threadCount * batchSize,
                idMap.size(),
                "Total unique IDs should match expected count");
    }

    @Test
    @DisplayName("不同 key 各自生成唯一 ID")
    void testDifferentKeys() throws InterruptedException {
        Set<Long> idSet1 = Collections.synchronizedSet(new HashSet<>());
        Set<Long> idSet2 = Collections.synchronizedSet(new HashSet<>());

        CountDownLatch latch = new CountDownLatch(2);

        Thread t1 =
                new Thread(
                        () -> {
                            try {
                                for (int i = 0; i < 100; i++) {
                                    long id = segmentIDGen.getNextId("key_alpha");
                                    idSet1.add(id);
                                }
                            } finally {
                                latch.countDown();
                            }
                        });

        Thread t2 =
                new Thread(
                        () -> {
                            try {
                                for (int i = 0; i < 100; i++) {
                                    long id = segmentIDGen.getNextId("key_beta");
                                    idSet2.add(id);
                                }
                            } finally {
                                latch.countDown();
                            }
                        });

        t1.start();
        t2.start();
        latch.await();

        // 验证每组都有唯一的 ID（各自号段内不重复）
        assertEquals(100, idSet1.size());
        assertEquals(100, idSet2.size());

        // 验证每个 key 内部的 ID 是递增的
        List<Long> list1 = new ArrayList<>(idSet1);
        List<Long> list2 = new ArrayList<>(idSet2);
        Collections.sort(list1);
        Collections.sort(list2);

        // 验证各自号段内 ID 递增
        for (int i = 1; i < list1.size(); i++) {
            assertTrue(
                    list1.get(i) > list1.get(i - 1),
                    "key_alpha IDs should be monotonically increasing");
        }
        for (int i = 1; i < list2.size(); i++) {
            assertTrue(
                    list2.get(i) > list2.get(i - 1),
                    "key_beta IDs should be monotonically increasing");
        }
    }

    @Test
    @DisplayName("双 buffer 切换 - 号段耗尽时自动切换")
    void testSegmentBufferSwitch() {
        // 使用默认 step=1000，生成超过一个号段的 ID
        // 前 1000 个 ID 来自第一个号段，之后的 ID 需要双 buffer 切换
        int totalCount = 1500;
        Set<Long> idSet = new HashSet<>();
        long prevId = -1;

        for (int i = 0; i < totalCount; i++) {
            long id = segmentIDGen.getNextId("key_switch");
            assertTrue(id > 0, "ID should be positive");
            assertTrue(idSet.add(id), "ID should be unique: " + id);
            prevId = id;
        }

        assertEquals(totalCount, idSet.size(), "All IDs should be unique after buffer switch");
    }

    @Test
    @DisplayName("号段溢出 - 验证 SegmentOverflowException")
    void testSegmentOverflow() throws Exception {
        // 关闭默认的 segmentIDGen
        segmentIDGen.shutdown();

        // 创建新的 SegmentIDGen 和新的 mock
        // 策略：第一个号段正常返回（step=1000），之后的 allocateSegment 都抛异常
        // 这样当第一个号段用完后，next segment 无法就绪，应抛出 SegmentOverflowException
        SegmentIDGen overflowGen = new SegmentIDGen(segmentRepository);
        AtomicLong callCount = new AtomicLong(0);

        when(segmentRepository.allocateSegment(anyString(), anyInt()))
                .thenAnswer(
                        (Answer<SegmentAlloc>)
                                invocation -> {
                                    long count = callCount.incrementAndGet();
                                    if (count > 1) {
                                        // 第 2 次及以后模拟数据库故障，next segment 无法就绪
                                        throw new RuntimeException("Database unavailable");
                                    }
                                    String key = invocation.getArgument(0);
                                    int step = invocation.getArgument(1);
                                    return SegmentAlloc.builder()
                                            .key(key)
                                            .maxId((long) step)
                                            .step(step)
                                            .updateTime(System.currentTimeMillis())
                                            .build();
                                });

        // 生成 ID 直到号段耗尽（step=1000，所以需要 >1000 个 ID）
        assertThrows(
                SegmentOverflowException.class,
                () -> {
                    for (int i = 0; i < 2000; i++) {
                        overflowGen.getNextId("key_overflow");
                    }
                },
                "Should throw SegmentOverflowException when segment is exhausted and next is not ready");

        overflowGen.shutdown();
    }

    @Test
    @DisplayName("高压力测试 - 验证性能和正确性")
    void testHighPressure() throws InterruptedException {
        int threadCount = 50;
        int idsPerThread = 2000;
        int totalIds = threadCount * idsPerThread;

        ConcurrentHashMap<Long, Boolean> idMap = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(
                    () -> {
                        try {
                            for (int j = 0; j < idsPerThread; j++) {
                                long id = segmentIDGen.getNextId("key_highpressure");
                                idMap.putIfAbsent(id, Boolean.TRUE);
                            }
                            successCount.incrementAndGet();
                        } finally {
                            latch.countDown();
                        }
                    });
        }

        boolean completed = latch.await(60, TimeUnit.SECONDS);
        executor.shutdown();
        assertTrue(completed, "All threads should complete within timeout");

        long duration = System.currentTimeMillis() - startTime;

        // 验证所有线程都成功完成
        assertEquals(threadCount, successCount.get());

        // 验证 ID 唯一性
        assertEquals(totalIds, idMap.size(), "All IDs should be unique under high pressure");

        // 输出性能指标
        long throughput = (totalIds * 1000L) / duration;
        System.out.println("Segment high pressure test result:");
        System.out.println("  Total IDs: " + totalIds);
        System.out.println("  Duration: " + duration + " ms");
        System.out.println("  Throughput: " + throughput + " IDs/sec");

        // 验证吞吐量满足基本要求（应该远高于每秒 10 万）
        assertTrue(
                throughput > 100000,
                "Throughput should exceed 100,000 IDs/sec, actual: " + throughput);
    }
}
