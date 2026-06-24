package io.adana.infinite.id.segment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.segment.SegmentIDGen;
import io.adana.infinite.framework.id.service.SegmentService;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

/**
 * SegmentService 单元测试
 *
 * <p>测试内容包括： 1. 单个 ID 生成（带/不带前缀） 2. 批量 ID 生成 3. 配置开关验证（segmentEnable） 4. 输入参数验证（空 key、非法前缀） 5.
 * 高并发场景下的正确性
 */
@DisplayName("SegmentService Test")
class SegmentServiceTest {

    @Mock private LeafProperties leafProperties;

    @Mock private SegmentIDGen segmentIDGen;

    private SegmentService segmentService;

    private final AtomicLong idCounter = new AtomicLong(1);

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        idCounter.set(1);

        when(leafProperties.getSegmentEnable()).thenReturn(true);

        // Mock segmentIDGen.getNextId() 返回递增的 ID
        when(segmentIDGen.getNextId(anyString()))
                .thenAnswer(invocation -> idCounter.getAndIncrement());

        segmentService = new SegmentService(leafProperties, segmentIDGen);
    }

    @Test
    @DisplayName("单个 ID 生成 - 验证基本功能")
    void testGetNextId() {
        BaseResponse<String> response = segmentService.getNextId(null, "order");
        assertEquals(ResultCodeEnum.RESULT_OK.getCode(), response.getCode());
        assertNotNull(response.getData());
        assertTrue(Long.parseLong(response.getData()) > 0, "Generated ID should be positive");
    }

    @Test
    @DisplayName("带前缀 ID 生成 - 验证前缀拼接")
    void testGetNextIdWithPrefix() {
        BaseResponse<String> response = segmentService.getNextId("ORD", "order");
        assertEquals(ResultCodeEnum.RESULT_OK.getCode(), response.getCode());
        assertNotNull(response.getData());
        assertTrue(response.getData().startsWith("ORD"), "ID should start with prefix 'ORD'");
        // 验证前缀后面的部分是数字
        String numericPart = response.getData().substring(3);
        assertTrue(Long.parseLong(numericPart) > 0, "Numeric part after prefix should be positive");
    }

    @Test
    @DisplayName("批量 ID 生成 - 验证数量和唯一性")
    void testGetNextIdBatch() {
        int count = 10;
        BaseResponse<List<String>> response = segmentService.getNextId(null, "order", count);
        assertEquals(ResultCodeEnum.RESULT_OK.getCode(), response.getCode());
        assertNotNull(response.getData());
        assertEquals(count, response.getData().size());

        // 验证 ID 唯一性
        Set<String> idSet = new HashSet<>(response.getData());
        assertEquals(count, idSet.size(), "All batch IDs should be unique");
    }

    @Test
    @DisplayName("批量 ID 生成带前缀 - 验证前缀拼接")
    void testGetNextIdBatchWithPrefix() {
        int count = 5;
        BaseResponse<List<String>> response = segmentService.getNextId("U", "user", count);
        assertEquals(ResultCodeEnum.RESULT_OK.getCode(), response.getCode());
        assertNotNull(response.getData());
        assertEquals(count, response.getData().size());

        for (String id : response.getData()) {
            assertTrue(id.startsWith("U"), "Each ID should start with prefix 'U'");
        }
    }

    @Test
    @DisplayName("segmentEnable=false 时返回错误响应")
    void testGetNextIdWhenDisabled() {
        when(leafProperties.getSegmentEnable()).thenReturn(false);

        BaseResponse<String> response = segmentService.getNextId(null, "order");
        assertNotEquals(
                ResultCodeEnum.RESULT_OK.getCode(),
                response.getCode(),
                "Should return error when segment mode is disabled");
    }

    @Test
    @DisplayName("key 为空时返回错误响应")
    void testGetNextIdWithEmptyKey() {
        BaseResponse<String> response = segmentService.getNextId(null, "");
        assertNotEquals(
                ResultCodeEnum.RESULT_OK.getCode(),
                response.getCode(),
                "Should return error when key is empty");

        BaseResponse<String> response2 = segmentService.getNextId(null, null);
        assertNotEquals(
                ResultCodeEnum.RESULT_OK.getCode(),
                response2.getCode(),
                "Should return error when key is null");
    }

    @Test
    @DisplayName("非法前缀时返回错误响应")
    void testGetNextIdWithInvalidPrefix() {
        // 前缀包含非法字符（如空格、特殊符号）
        BaseResponse<String> response = segmentService.getNextId("ORD!", "order");
        assertNotEquals(
                ResultCodeEnum.RESULT_OK.getCode(),
                response.getCode(),
                "Should return error when prefix contains invalid characters");

        BaseResponse<String> response2 = segmentService.getNextId("ORD ID", "order");
        assertNotEquals(
                ResultCodeEnum.RESULT_OK.getCode(),
                response2.getCode(),
                "Should return error when prefix contains spaces");
    }

    @Test
    @DisplayName("合法前缀格式 - 验证各种合法前缀")
    void testValidPrefixFormats() {
        // 字母数字下划线连字符都合法
        String[] validPrefixes = {"ORD", "U", "test-1", "my_key", "ABC123"};

        for (String prefix : validPrefixes) {
            BaseResponse<String> response = segmentService.getNextId(prefix, "order");
            assertEquals(
                    ResultCodeEnum.RESULT_OK.getCode(),
                    response.getCode(),
                    "Prefix '" + prefix + "' should be valid");
            assertTrue(
                    response.getData().startsWith(prefix),
                    "ID should start with prefix '" + prefix + "'");
        }
    }

    @Test
    @DisplayName("批量生成 - count 超出范围时返回错误")
    void testBatchCountOutOfRange() {
        // count = 0
        BaseResponse<List<String>> response1 = segmentService.getNextId(null, "order", 0);
        assertNotEquals(
                ResultCodeEnum.RESULT_OK.getCode(),
                response1.getCode(),
                "Should return error when count is 0");

        // count 超过 MAX_BATCH_SIZE (10000)
        BaseResponse<List<String>> response2 = segmentService.getNextId(null, "order", 10001);
        assertNotEquals(
                ResultCodeEnum.RESULT_OK.getCode(),
                response2.getCode(),
                "Should return error when count exceeds MAX_BATCH_SIZE");
    }

    @Test
    @DisplayName("高并发 ID 生成 - 验证唯一性")
    void testConcurrentGetNextId() throws InterruptedException {
        int threadCount = 20;
        int idsPerThread = 500;
        int totalIds = threadCount * idsPerThread;

        ConcurrentHashMap<String, Boolean> idMap = new ConcurrentHashMap<>();
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(
                    () -> {
                        try {
                            for (int j = 0; j < idsPerThread; j++) {
                                BaseResponse<String> response =
                                        segmentService.getNextId(null, "order");
                                if (response.getCode() == ResultCodeEnum.RESULT_OK.getCode()
                                        && response.getData() != null) {
                                    Boolean existing =
                                            idMap.putIfAbsent(response.getData(), Boolean.TRUE);
                                    if (existing != null) {
                                        fail("Duplicate ID detected: " + response.getData());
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

        assertEquals(threadCount, successCount.get(), "All threads should complete successfully");
        assertEquals(totalIds, idMap.size(), "Total unique IDs should match expected count");
    }
}
