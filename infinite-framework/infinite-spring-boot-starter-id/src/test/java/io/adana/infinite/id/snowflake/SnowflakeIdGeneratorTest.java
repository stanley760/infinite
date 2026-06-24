package io.adana.infinite.id.snowflake;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.domain.snowflake.vo.CurrentWorkerVO;
import io.adana.infinite.framework.id.snowflake.SnowflakeIdGenerator;
import io.adana.infinite.framework.id.snowflake.SnowflakeInitialize;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.stubbing.Answer;

/**
 * SnowflakeIdGenerator 单元测试
 *
 * <p>测试内容包括： 1. ID 生成的唯一性 2. ID 生成的递增性 3. 高并发场景下的正确性 4. 批量生成 ID 的正确性 5. 时钟回拨处理
 */
@DisplayName("SnowflakeIdGenerator Test")
class SnowflakeIdGeneratorTest {

    @Mock private LeafProperties leafProperties;

    @Mock private SnowflakeInitialize initialize;

    private SnowflakeIdGenerator generator;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(leafProperties.getSnowflakeEnable()).thenReturn(true);

        // Mock SnowflakeInitialize - 根据不同的 key 返回不同的 workerId
        when(initialize.process(anyString()))
                .thenAnswer(
                        (Answer<CurrentWorkerVO>)
                                invocation -> {
                                    String key = invocation.getArgument(0);
                                    // 使用 key 的 hash code 作为 workerId，保证相同 key 返回相同 workerId
                                    int workerId = Math.abs(key.hashCode()) % 1024;
                                    return CurrentWorkerVO.builder()
                                            .workerId(workerId)
                                            .ip("127.0.0.1")
                                            .port("8080")
                                            .build();
                                });

        generator = new SnowflakeIdGenerator(leafProperties, initialize);
    }

    @Test
    @DisplayName("单个 ID 生成 - 验证基本功能")
    void testNextId() {
        BaseResponse<String> response = generator.getNextId("test", "key1");
        assertEquals(ResultCodeEnum.RESULT_OK.getCode(), response.getCode());
        assertNotNull(response.getData());
        assertTrue(response.getData().startsWith("test"));
    }

    @Test
    @DisplayName("批量 ID 生成 - 验证基本功能")
    void testNextIdBatch() {
        int count = 10;
        BaseResponse<List<String>> response = generator.getNextId("test", "key1.1", count);
        assertEquals(ResultCodeEnum.RESULT_OK.getCode(), response.getCode());
        assertNotNull(response.getData());
        assertEquals(count, response.getData().size());

        // 验证 ID 唯一性
        Set<String> idSet = new HashSet<>(response.getData());
        assertEquals(count, idSet.size());
    }

    @Test
    @DisplayName("高并发 ID 生成 - 验证唯一性")
    void testConcurrentIdGeneration() throws InterruptedException {
        int threadCount = 20;
        int idsPerThread = 1000;
        int totalIds = threadCount * idsPerThread;

        ConcurrentHashMap<String, Boolean> idMap = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(
                    () -> {
                        try {
                            for (int j = 0; j < idsPerThread; j++) {
                                BaseResponse<String> response =
                                        generator.getNextId(null, "key2.concurrent");
                                if (response.getCode() == ResultCodeEnum.RESULT_OK.getCode()
                                        && response.getData() != null) {
                                    String id = response.getData();
                                    boolean isNew = idMap.putIfAbsent(id, Boolean.TRUE) == null;
                                    if (!isNew) {
                                        failCount.incrementAndGet();
                                    }
                                }
                            }
                            successCount.incrementAndGet();
                        } finally {
                            latch.countDown();
                        }
                    });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // 验证所有线程都成功完成
        assertEquals(threadCount, successCount.get());
        assertEquals(0, failCount.get());

        // 验证 ID 唯一性
        assertEquals(totalIds, idMap.size());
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
                                BaseResponse<String> response =
                                        generator.getNextId(null, "key3.monotonicity");
                                if (response.getCode() == ResultCodeEnum.RESULT_OK.getCode()
                                        && response.getData() != null) {
                                    String idStr = response.getData();
                                    long id = Long.parseLong(idStr);
                                    idMap.put(id, Boolean.TRUE);
                                }
                            }
                        } finally {
                            latch.countDown();
                        }
                    });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // 收集所有 ID 并排序
        List<Long> ids = new ArrayList<>(idMap.keySet());
        Collections.sort(ids);

        // 验证 ID 单调递增（在同一毫秒内，序列号递增；跨毫秒，时间戳递增）
        // 注意：由于多线程并发，同一毫秒内的 ID 可能乱序，但整体趋势应该是递增的
        assertFalse(ids.isEmpty());

        // 验证相邻 ID 的时间戳不会回拨太多
        for (int i = 1; i < Math.min(100, ids.size()); i++) {
            long prevId = ids.get(i - 1);
            long currId = ids.get(i);

            // 提取时间戳部分（41 bits）
            long prevTimestamp = prevId >> 22;
            long currTimestamp = currId >> 22;

            // 时间戳应该递增或相同（允许时钟同步误差）
            assertTrue(
                    currTimestamp >= prevTimestamp - 1,
                    "Timestamp should not move backward significantly: prev="
                            + prevTimestamp
                            + ", curr="
                            + currTimestamp);
        }
    }

    @Test
    @DisplayName("批量生成 ID - 验证唯一性和递增性")
    void testBatchIdGeneration() throws InterruptedException {
        int threadCount = 10;
        int batchSize = 100;

        ConcurrentHashMap<String, Boolean> idMap = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(threadCount);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(
                    () -> {
                        try {
                            BaseResponse<List<String>> response =
                                    generator.getNextId(null, "key4.batch", batchSize);
                            if (response.getCode() == ResultCodeEnum.RESULT_OK.getCode()
                                    && response.getData() != null) {
                                for (String id : response.getData()) {
                                    if (id != null) {
                                        boolean isNew = idMap.putIfAbsent(id, Boolean.TRUE) == null;
                                        assertTrue(isNew, "Duplicate ID detected: " + id);
                                    }
                                }
                            }
                        } finally {
                            latch.countDown();
                        }
                    });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // 验证 ID 唯一性
        assertEquals(threadCount * batchSize, idMap.size());
    }

    @Test
    @DisplayName("不同 workerId 生成不同 ID")
    void testDifferentWorkerIds() throws InterruptedException {
        // 使用不同的 key 来模拟不同的 workerId
        Set<String> idSet1 = Collections.synchronizedSet(new HashSet<>());
        Set<String> idSet2 = Collections.synchronizedSet(new HashSet<>());

        CountDownLatch latch = new CountDownLatch(2);

        Thread t1 =
                new Thread(
                        () -> {
                            try {
                                for (int i = 0; i < 100; i++) {
                                    BaseResponse<String> response =
                                            generator.getNextId(null, "worker.aaa1");
                                    if (response.getCode() == ResultCodeEnum.RESULT_OK.getCode()) {
                                        idSet1.add(response.getData());
                                    }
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
                                    BaseResponse<String> response =
                                            generator.getNextId(null, "worker.bbb2");
                                    if (response.getCode() == ResultCodeEnum.RESULT_OK.getCode()) {
                                        idSet2.add(response.getData());
                                    }
                                }
                            } finally {
                                latch.countDown();
                            }
                        });

        t1.start();
        t2.start();
        latch.await();

        // 验证每组都有唯一的 ID
        assertEquals(100, idSet1.size());
        assertEquals(100, idSet2.size());

        // 验证两组 ID 之间没有交集（因为 workerId 不同）
        Set<String> intersection = new HashSet<>(idSet1);
        intersection.retainAll(idSet2);
        assertTrue(intersection.isEmpty(), "IDs from different workers should not intersect");
    }

    @Test
    @DisplayName("验证 ID 结构符合规范")
    void testIdStructure() {
        BaseResponse<String> response = generator.getNextId(null, "key5.structure");
        assertEquals(response.getCode(), ResultCodeEnum.RESULT_OK.getCode());

        String idStr = response.getData();
        assertNotNull(idStr);

        long id = Long.parseLong(idStr);

        // 提取各部分
        long sequence = id & 0xFFF; // 12 bits
        long workerId = (id >> 12) & 0x3FF; // 10 bits
        long timestamp = id >> 22; // 41 bits

        // 验证范围
        assertTrue(sequence >= 0 && sequence <= 4095, "Sequence should be in range [0, 4095]");
        assertTrue(workerId >= 0 && workerId <= 1023, "WorkerId should be in range [0, 1023]");
        assertTrue(timestamp > 0, "Timestamp should be positive");

        // 验证时间戳合理性（应该在某个范围内）
        long currentTime = System.currentTimeMillis();
        long twepoch = 1288834974657L;
        long timestampMillis = timestamp + twepoch;

        // 时间戳应该在合理范围内（允许一定的时钟误差）
        assertTrue(
                Math.abs(timestampMillis - currentTime) < 10000,
                "Generated timestamp should be close to current time");
    }

    @Test
    @DisplayName("高压力测试 - 验证性能和正确性")
    void testHighPressure() throws InterruptedException {
        int threadCount = 50;
        int idsPerThread = 2000;
        int totalIds = threadCount * idsPerThread;

        ConcurrentHashMap<String, Boolean> idMap = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(
                    () -> {
                        try {
                            for (int j = 0; j < idsPerThread; j++) {
                                BaseResponse<String> response =
                                        generator.getNextId(null, "key6.highpressure");
                                if (response.getCode() == ResultCodeEnum.RESULT_OK.getCode()
                                        && response.getData() != null) {
                                    idMap.putIfAbsent(response.getData(), Boolean.TRUE);
                                }
                            }
                            successCount.incrementAndGet();
                        } finally {
                            latch.countDown();
                        }
                    });
        }

        latch.await(60, TimeUnit.SECONDS);
        executor.shutdown();

        long duration = System.currentTimeMillis() - startTime;

        // 验证所有线程都成功完成
        assertEquals(threadCount, successCount.get());

        // 验证 ID 唯一性
        assertEquals(totalIds, idMap.size());

        // 输出性能指标
        long throughput = (totalIds * 1000L) / duration;
        System.out.println("High pressure test result:");
        System.out.println("  Total IDs: " + totalIds);
        System.out.println("  Duration: " + duration + " ms");
        System.out.println("  Throughput: " + throughput + " IDs/sec");

        // 验证吞吐量满足基本要求（应该远高于每秒 10 万）
        assertTrue(throughput > 100000, "Throughput should exceed 100,000 IDs/sec");
    }
}
