package io.adana.infinite.framework.lock.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import io.adana.infinite.framework.lock.domain.DistributedLockProperties;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class EtcdLockServiceImplTest {

    @Mock private EtcdClientApi etcdClientApi;

    @Mock private DistributedLockProperties properties;

    private EtcdLockServiceImpl etcdLockService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        etcdLockService = new EtcdLockServiceImpl(etcdClientApi, properties);

        // 设置默认属性
        when(properties.getExpire()).thenReturn(30000L);
        when(properties.getAcquireLockTimeout()).thenReturn(3000L);
        when(properties.getRetryIntervalTimeout()).thenReturn(200L);
        when(properties.getRetryTimes()).thenReturn(5);
    }

    @Test
    void testAcquireLockSuccess() throws Exception {
        // 模拟 EtcdClientApi 的行为
        String lockKey = "test-lock";
        String lockValue = "test-value";
        String expectedPath = "/infinite/locks/" + lockKey;
        Long leaseId = 12345L;

        // 当 checkExists 被调用时返回 null 表示锁不存在
        when(etcdClientApi.exists(expectedPath))
                .thenReturn(CompletableFuture.completedFuture(false));
        when(etcdClientApi.grantLease(anyLong()))
                .thenReturn(CompletableFuture.completedFuture(leaseId));
        when(etcdClientApi.putWithLease(anyString(), anyString(), anyLong()))
                .thenReturn(CompletableFuture.completedFuture(null));

        // 测试获取锁
        Long result = etcdLockService.acquire(lockKey, lockValue, 30000L, 3000L);

        assertNotNull(result);
        assertEquals(leaseId, result);
        verify(etcdClientApi, times(1)).grantLease(anyLong());
        verify(etcdClientApi, times(1)).putWithLease(anyString(), anyString(), anyLong());
    }

    @Test
    void testAcquireLockTimeout() {
        // 模拟锁一直存在，导致超时
        String lockKey = "test-lock";
        String lockValue = "test-value";
        String expectedPath = "/infinite/locks/" + lockKey;
        KeyValue existingNode = mock(KeyValue.class);
        when(existingNode.getValue()).thenReturn(lockValue);

        when(etcdClientApi.exists(expectedPath))
                .thenReturn(CompletableFuture.completedFuture(true));
        when(etcdClientApi.get(expectedPath))
                .thenReturn(CompletableFuture.completedFuture(existingNode));

        // 设置超时时间很短，确保会超时
        long acquireLockTimeout = 100L;

        // 测试超时
        Exception exception =
                assertThrows(
                        Exception.class,
                        () -> {
                            etcdLockService.acquire(lockKey, lockValue, 30000L, acquireLockTimeout);
                        });

        assertTrue(exception.getMessage().contains("Failed to acquire lock"));
    }

    @Test
    void testReleaseLockSuccess() {
        // 模拟锁存在且值匹配的情况
        String lockKey = "test-lock";
        String lockValue = "test-value";
        String expectedPath = "/infinite/locks/" + lockKey;
        Long leaseId = 12345L;

        KeyValue existingNode = mock(KeyValue.class);
        when(existingNode.getValue()).thenReturn(lockValue);
        when(etcdClientApi.get(expectedPath))
                .thenReturn(CompletableFuture.completedFuture(existingNode));
        when(etcdClientApi.delete(expectedPath))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(etcdClientApi.revokeLease(leaseId))
                .thenReturn(CompletableFuture.completedFuture(null));

        // 测试释放锁
        Boolean result = etcdLockService.release(lockKey, lockValue, leaseId);

        assertTrue(result);
        verify(etcdClientApi, times(1)).delete(anyString());
        verify(etcdClientApi, times(1)).revokeLease(anyLong());
    }

    @Test
    void testReleaseLockNotFound() {
        // 模拟锁不存在的情况
        String lockKey = "test-lock";
        String lockValue = "test-value";
        String expectedPath = "/infinite/locks/" + lockKey;

        when(etcdClientApi.get(expectedPath)).thenReturn(CompletableFuture.completedFuture(null));

        // 测试释放不存在的锁
        Boolean result = etcdLockService.release(lockKey, lockValue, 12345L);

        assertFalse(result);
        verify(etcdClientApi, never()).delete(anyString());
        verify(etcdClientApi, never()).revokeLease(anyLong());
    }

    @Test
    void testReleaseLockValueMismatch() {
        // 模拟锁存在但值不匹配的情况
        String lockKey = "test-lock";
        String lockValue = "test-value";
        String otherValue = "other-value";
        String expectedPath = "/infinite/locks/" + lockKey;
        Long leaseId = 12345L;

        KeyValue existingNode = mock(KeyValue.class);
        when(existingNode.getValue()).thenReturn(otherValue);
        when(etcdClientApi.get(expectedPath))
                .thenReturn(CompletableFuture.completedFuture(existingNode));

        // 测试释放值不匹配的锁
        Boolean result = etcdLockService.release(lockKey, lockValue, leaseId);

        assertFalse(result);
        verify(etcdClientApi, never()).delete(anyString());
        verify(etcdClientApi, never()).revokeLease(anyLong());
    }
}
