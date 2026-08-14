package io.adana.infinite.dtp;

import static org.junit.jupiter.api.Assertions.*;

import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.executor.NamedThreadFactory;
import io.adana.infinite.dtp.queque.VariableLinkedBlockingQueue;
import io.adana.infinite.dtp.registry.DtpRegistry;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * DtpRegistry 基本操作单元测试：注册、查询、反注册。
 *
 * <p>刷新逻辑与 Spring 上下文耦合较深，由集成测试覆盖； 本类仅验证注册表的增删查语义。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-13
 */
class DtpRegistryRefreshTest {

    private static final AtomicInteger COUNTER = new AtomicInteger(0);

    private static String uniqueName(String prefix) {
        return prefix + "-" + COUNTER.incrementAndGet();
    }

    /**
     * 构建一个最小可用的 DtpExecutor：可变容量队列 + 默认拒绝策略。
     *
     * @param name 线程池名称
     * @return 已命名的 DtpExecutor
     */
    private static DtpExecutor newDtpExecutor(String name) {
        BlockingQueue<Runnable> queue = new VariableLinkedBlockingQueue<>(16);
        DtpExecutor executor =
                new DtpExecutor(
                        1,
                        2,
                        60,
                        java.util.concurrent.TimeUnit.SECONDS,
                        queue,
                        new NamedThreadFactory(name),
                        new ThreadPoolExecutor.AbortPolicy());
        executor.setThreadPoolName(name);
        return executor;
    }

    /**
     * 从注册表移除测试线程池，避免用例间相互污染。
     *
     * @param name 线程池名称
     */
    private static void unregister(String name) {
        ExecutorWrapper removed = DtpRegistry.getAllExecutors().remove(name);
        if (removed != null && removed.getExecutor() instanceof DtpExecutor) {
            removed.getExecutor().shutdownNow();
        }
    }

    @Test
    void testRegisterAndGetExecutor() {
        String name = uniqueName("register-get");
        DtpExecutor executor = newDtpExecutor(name);
        try {
            DtpRegistry.registerExecutor(new ExecutorWrapper(executor), "test");

            assertNotNull(DtpRegistry.getExecutor(name));
            assertEquals(name, ((DtpExecutor) DtpRegistry.getExecutor(name)).getThreadPoolName());
        } finally {
            unregister(name);
        }
    }

    @Test
    void testGetDtpExecutor() {
        String name = uniqueName("get-dtp");
        DtpExecutor executor = newDtpExecutor(name);
        try {
            DtpRegistry.registerExecutor(new ExecutorWrapper(executor), "test");

            DtpExecutor found = DtpRegistry.getDtpExecutor(name);
            assertEquals(name, found.getThreadPoolName());
        } finally {
            unregister(name);
        }
    }

    @Test
    void testGetExecutorNotFoundThrows() {
        assertThrows(
                IllegalArgumentException.class,
                () -> DtpRegistry.getExecutor("nonexistent-" + System.nanoTime()));
    }

    @Test
    void testGetDtpExecutorNotFoundThrows() {
        assertThrows(
                IllegalArgumentException.class,
                () -> DtpRegistry.getDtpExecutor("nonexistent-" + System.nanoTime()));
    }

    @Test
    void testUnregisterExecutor() {
        String name = uniqueName("unregister");
        DtpExecutor executor = newDtpExecutor(name);
        try {
            DtpRegistry.registerExecutor(new ExecutorWrapper(executor), "test");
            assertNotNull(DtpRegistry.getExecutor(name));

            unregister(name);

            assertThrows(IllegalArgumentException.class, () -> DtpRegistry.getExecutor(name));
        } finally {
            unregister(name);
        }
    }

    @Test
    void testGetAllExecutorNames() {
        String name = uniqueName("all-names");
        DtpExecutor executor = newDtpExecutor(name);
        try {
            DtpRegistry.registerExecutor(new ExecutorWrapper(executor), "test");
            assertTrue(DtpRegistry.getAllExecutorNames().contains(name));
        } finally {
            unregister(name);
        }
    }

    @Test
    void testGetAllExecutors() {
        String name = uniqueName("all-executors");
        DtpExecutor executor = newDtpExecutor(name);
        try {
            DtpRegistry.registerExecutor(new ExecutorWrapper(executor), "test");
            assertTrue(DtpRegistry.getAllExecutors().containsKey(name));
        } finally {
            unregister(name);
        }
    }

    @Test
    void testRegisterDuplicateIsIdempotent() {
        String name = uniqueName("dup-register");
        DtpExecutor executor = newDtpExecutor(name);
        try {
            DtpRegistry.registerExecutor(new ExecutorWrapper(executor), "test");
            // 同名重复注册：putIfAbsent 保证幂等，仍是第一个
            DtpRegistry.registerExecutor(new ExecutorWrapper(executor), "test2");

            assertNotNull(DtpRegistry.getExecutor(name));
        } finally {
            unregister(name);
        }
    }

    @Test
    void testGetExecutorWrapper() {
        String name = uniqueName("wrapper");
        DtpExecutor executor = newDtpExecutor(name);
        try {
            DtpRegistry.registerExecutor(new ExecutorWrapper(executor), "test");

            ExecutorWrapper wrapper = DtpRegistry.getExecutorWrapper(name);
            assertNotNull(wrapper);
            assertEquals(name, wrapper.getThreadPoolName());
        } finally {
            unregister(name);
        }
    }
}
