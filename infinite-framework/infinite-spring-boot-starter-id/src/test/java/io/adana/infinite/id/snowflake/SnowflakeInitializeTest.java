package io.adana.infinite.id.snowflake;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import io.adana.infinite.framework.common.utils.IpUtil;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.framework.id.coordinator.CoordinatorApi;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.domain.po.EndPoint;
import io.adana.infinite.framework.id.domain.snowflake.vo.CurrentWorkerVO;
import io.adana.infinite.framework.id.snowflake.SnowflakeInitialize;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.core.env.Environment;

/**
 * SnowflakeInitialize 单元测试
 *
 * <p>核心测试场景： 1. 首次启动 — 父节点不存在，创建根节点 2. 正常重启 — 父节点存在，复用已有 workerId 3. 过期节点回收 — 下线实例的节点被主动删除 4.
 * 全部节点过期回收 — 回收后视为首次启动 5. 部分节点过期回收 — 仅回收过期节点，保留存活节点 6. 回收异常容错 — 回收失败不影响主流程 7. 本地文件兜底 — 协调器不可用时从本地加载
 * 8. 可配置过期阈值
 *
 * <p>注意事项： - IpUtil.getIp() 是静态方法，无法用标准 Mockito mock。 测试中使用 IpUtil.getIp() 的真实返回值构建 NODE_PATH
 * 和子节点名称， 确保 updateByRootNode 中 nodeMap.get(url) 能正确匹配。 - scheduledUploadData 启动守护线程每 3 秒调用
 * coordinator.setData， 每个 mock 场景都必须 stub coordinator.setData 避免异常。 - storeLocalWorkerId
 * 会写本地磁盘文件，测试中通过 mock coordinator 让流程走到断言即可。
 */
@DisplayName("SnowflakeInitialize Test")
class SnowflakeInitializeTest {

    private static final String NODE_PATH = "/snowflake/test-app/order/forever";

    /**
     * Use the real IP from IpUtil.getIp() to match what SnowflakeInitialize actually uses.
     * IpUtil.getIp() is a static method that reads from the network interface; it cannot be mocked
     * with standard Mockito. Using the real return value ensures that nodeMap.get(url) in
     * updateByRootNode can find the correct match.
     */
    private static final String IP = IpUtil.getIp();

    private static final String PORT = "8080";

    @Mock private LeafProperties leafProperties;
    @Mock private CoordinatorApi coordinator;
    @Mock private Environment environment;
    private SnowflakeInitialize snowflakeInitialize;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        when(leafProperties.getName()).thenReturn("test-app");
        when(leafProperties.getNodeExpiredThresholdMs()).thenReturn(30000L);
        when(environment.getProperty("server.port")).thenReturn(PORT);

        // Default stubs: scheduledUploadData calls coordinator.setData every 3s
        doNothing().when(coordinator).setData(anyString(), anyString());

        snowflakeInitialize = new SnowflakeInitialize(leafProperties, coordinator, environment);
    }

    // ========================================================================
    // Helper methods
    // ========================================================================

    /** Build EndPoint JSON as byte array */
    private byte[] buildEndPointData(String ip, String port, long currentTime) {
        EndPoint endPoint = new EndPoint(ip, port, currentTime);
        return JacksonUtil.toJsonString(endPoint).getBytes(StandardCharsets.UTF_8);
    }

    /** Build the full path for a child node */
    private String fullPath(String childNode) {
        return NODE_PATH + "/" + childNode;
    }

    /** Build a child node name in the format: ip:port-workerId */
    private String childNode(String ip, String port, int workerId) {
        return ip + ":" + port + "-" + workerId;
    }

    /**
     * Mock a CoordinatorStat that reports exists=true. Must be called as a standalone statement,
     * NOT inside when().thenReturn(), because it internally calls mock()/when() which would
     * interfere with Mockito's unfinished stubbing state machine.
     */
    private CoordinatorApi.CoordinatorStat mockExistsStat() {
        CoordinatorApi.CoordinatorStat stat = mock(CoordinatorApi.CoordinatorStat.class);
        when(stat.exists()).thenReturn(true);
        return stat;
    }

    /**
     * Mock a CoordinatorStat that reports exists=false. Same caveat as mockExistsStat() — call as a
     * standalone statement.
     */
    private CoordinatorApi.CoordinatorStat mockNotExistsStat() {
        CoordinatorApi.CoordinatorStat stat = mock(CoordinatorApi.CoordinatorStat.class);
        when(stat.exists()).thenReturn(false);
        return stat;
    }

    // ========================================================================
    // 首次启动
    // ========================================================================

    @Nested
    @DisplayName("首次启动场景")
    class FirstTimeStartup {

        @Test
        @DisplayName("父节点不存在时，创建根节点并分配 workerId=0")
        void testCreateRootNodeWhenNotExists() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockNotExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            // createSpecialNode → createPersistentSequential
            String createdPath = fullPath(childNode(IP, PORT, 0));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(createdPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            // createRootNode sets workerId=0 explicitly after createSpecialNode
            assertEquals(0, result.getWorkerId());
            verify(coordinator).createPersistentSequential(eq(NODE_PATH), anyString());
        }
    }

    // ========================================================================
    // 正常重启，复用已有 workerId
    // ========================================================================

    @Nested
    @DisplayName("正常重启场景")
    class NormalRestart {

        @Test
        @DisplayName("父节点存在且有当前实例的节点 — 复用 workerId")
        void testReuseExistingWorkerId() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String activeChild = childNode(IP, PORT, 3);
            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(activeChild))
                    .thenReturn(Collections.singletonList(activeChild));

            // Heartbeat 3 seconds ago — within threshold, not reclaimed
            when(coordinator.getData(fullPath(activeChild)))
                    .thenReturn(buildEndPointData(IP, PORT, System.currentTimeMillis() - 3000));

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            assertEquals(3, result.getWorkerId());
            // Should NOT create a new node
            verify(coordinator, never()).createPersistentSequential(anyString(), anyString());
            // Should NOT delete any node
            verify(coordinator, never()).deleteNode(anyString());
        }
    }

    // ========================================================================
    // 过期节点回收
    // ========================================================================

    @Nested
    @DisplayName("过期节点回收")
    class ReclaimExpiredNodes {

        @Test
        @DisplayName("过期节点被回收 — currentTime 超过阈值")
        void testReclaimExpiredNode() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String expiredChild = childNode("10.0.1.10", "8081", 2);
            String activeChild = childNode(IP, PORT, 5);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Arrays.asList(expiredChild, activeChild))
                    .thenReturn(Collections.singletonList(activeChild));

            // Expired: 60 seconds ago — exceeds 30s threshold
            when(coordinator.getData(fullPath(expiredChild)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 60_000));

            // Active: 3 seconds ago — within threshold
            when(coordinator.getData(fullPath(activeChild)))
                    .thenReturn(buildEndPointData(IP, PORT, System.currentTimeMillis() - 3000));

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator).deleteNode(fullPath(expiredChild));
            verify(coordinator, never()).deleteNode(fullPath(activeChild));
            assertEquals(5, result.getWorkerId());
        }

        @Test
        @DisplayName("全部节点过期回收后 — 视为首次启动，创建新节点")
        void testReclaimAllNodesThenCreateNew() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String expiredChild1 = childNode("10.0.1.10", "8081", 0);
            String expiredChild2 = childNode("10.0.1.11", "8082", 1);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Arrays.asList(expiredChild1, expiredChild2))
                    .thenReturn(Collections.emptyList());

            when(coordinator.getData(fullPath(expiredChild1)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 60_000));
            when(coordinator.getData(fullPath(expiredChild2)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.11", "8082", System.currentTimeMillis() - 120_000));

            // After all reclaimed → createSpecialNode
            String newPath = fullPath(childNode(IP, PORT, 2));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(newPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator).deleteNode(fullPath(expiredChild1));
            verify(coordinator).deleteNode(fullPath(expiredChild2));
            verify(coordinator).createPersistentSequential(eq(NODE_PATH), anyString());
            assertEquals(2, result.getWorkerId());
        }

        @Test
        @DisplayName("存活节点不会被误回收 — currentTime 在阈值内")
        void testActiveNodeNotReclaimed() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String activeChild1 = childNode("10.0.1.10", "8081", 1);
            String activeChild2 = childNode("10.0.1.11", "8082", 2);
            String activeChild3 = childNode(IP, PORT, 3);

            List<String> allActive = Arrays.asList(activeChild1, activeChild2, activeChild3);
            when(coordinator.getChildren(NODE_PATH)).thenReturn(allActive).thenReturn(allActive);

            when(coordinator.getData(fullPath(activeChild1)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 2000));
            when(coordinator.getData(fullPath(activeChild2)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.11", "8082", System.currentTimeMillis() - 10_000));
            when(coordinator.getData(fullPath(activeChild3)))
                    .thenReturn(buildEndPointData(IP, PORT, System.currentTimeMillis() - 5000));

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator, never()).deleteNode(anyString());
            assertEquals(3, result.getWorkerId());
        }

        @Test
        @DisplayName("边界条件 — 节点未超过阈值不被回收（必须严格超过）")
        void testNodeBelowThresholdNotReclaimed() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String activeChild = childNode(IP, PORT, 7);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(activeChild))
                    .thenReturn(Collections.singletonList(activeChild));

            // Heartbeat 29 seconds ago — clearly below the 30s threshold.
            // Note: We cannot reliably test elapsed == threshold because
            // System.currentTimeMillis() is called at different times in
            // buildEndPointData (test thread) and reclaimExpiredNodes (same thread,
            // but a few ms later), causing elapsed to drift slightly above threshold.
            // The critical behavior being tested is: elapsed <= threshold → not reclaimed.
            when(coordinator.getData(fullPath(activeChild)))
                    .thenReturn(buildEndPointData(IP, PORT, System.currentTimeMillis() - 29_000));

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator, never()).deleteNode(anyString());
            assertEquals(7, result.getWorkerId());
        }

        @Test
        @DisplayName("边界条件 — 节点刚好超过阈值 1ms 被回收")
        void testNodeJustOverThresholdIsReclaimed() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            long threshold = 30000L;
            String expiredChild = childNode("10.0.1.99", "9999", 9);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(expiredChild))
                    .thenReturn(Collections.emptyList());

            when(coordinator.getData(fullPath(expiredChild)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.99",
                                    "9999",
                                    System.currentTimeMillis() - threshold - 1));

            String newPath = fullPath(childNode(IP, PORT, 10));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(newPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator).deleteNode(fullPath(expiredChild));
        }
    }

    // ========================================================================
    // 回收异常容错
    // ========================================================================

    @Nested
    @DisplayName("回收异常容错")
    class ReclaimErrorTolerance {

        @Test
        @DisplayName("节点数据为空时 — 跳过回收，不影响主流程")
        void testSkipReclaimWhenDataIsNull() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String activeChild = childNode(IP, PORT, 4);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(activeChild))
                    .thenReturn(Collections.singletonList(activeChild));

            // getData returns null → reclaimExpiredNodes skips this node
            when(coordinator.getData(fullPath(activeChild))).thenReturn(null);

            // After reclaim (no deletion), the main flow enters the forEach block.
            // nodeMap is populated from the child name "10.0.1.5:8080-4".
            // Then checkInitTimeStamp calls getData again → returns null.
            // With the source code fix (null check in checkInitTimeStamp), it returns true.
            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            // Key assertion: reclaimExpiredNodes did not delete anything
            verify(coordinator, never()).deleteNode(anyString());
            // WorkerId parsed from child node name
            assertEquals(4, result.getWorkerId());
        }

        @Test
        @DisplayName("删除节点异常时 — 跳过该节点，继续回收其他节点")
        void testContinueReclaimOnDeleteError() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String expiredChild1 = childNode("10.0.1.10", "8081", 1);
            String expiredChild2 = childNode("10.0.1.11", "8082", 2);

            // After reclaim: child1 delete failed (still exists), child2 deleted
            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Arrays.asList(expiredChild1, expiredChild2))
                    .thenReturn(Collections.singletonList(expiredChild1)); // child1 still there

            when(coordinator.getData(fullPath(expiredChild1)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 60_000));
            when(coordinator.getData(fullPath(expiredChild2)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.11", "8082", System.currentTimeMillis() - 60_000));

            // First delete fails
            doThrow(new RuntimeException("Connection refused"))
                    .when(coordinator)
                    .deleteNode(fullPath(expiredChild1));
            // Second delete succeeds
            doNothing().when(coordinator).deleteNode(fullPath(expiredChild2));

            // After reclaim, only expiredChild1 remains. Current instance not in list.
            // Will go to else branch → createSpecialNode
            String newPath = fullPath(childNode(IP, PORT, 3));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(newPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            // Attempted to delete both (first failed, second succeeded)
            verify(coordinator).deleteNode(fullPath(expiredChild1));
            verify(coordinator).deleteNode(fullPath(expiredChild2));
            // Main flow continues — new node created
            verify(coordinator).createPersistentSequential(eq(NODE_PATH), anyString());
            assertEquals(3, result.getWorkerId());
        }

        @Test
        @DisplayName("getData 异常时 — 跳过该节点，不影响其他节点回收")
        void testSkipReclaimOnGetDataError() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String errorChild = childNode("10.0.1.10", "8081", 1);
            String expiredChild = childNode("10.0.1.11", "8082", 2);

            // After reclaim: errorChild skipped (getData failed), expiredChild reclaimed
            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Arrays.asList(errorChild, expiredChild))
                    .thenReturn(Collections.singletonList(errorChild)); // errorChild still there

            // First node getData throws exception
            when(coordinator.getData(fullPath(errorChild)))
                    .thenThrow(new RuntimeException("etcd server unavailable"));

            // Second node is expired and reclaimed
            when(coordinator.getData(fullPath(expiredChild)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.11", "8082", System.currentTimeMillis() - 60_000));

            // After reclaim, only errorChild remains. Current instance not in list.
            // Will go to else branch → createSpecialNode
            String newPath = fullPath(childNode(IP, PORT, 3));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(newPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            // errorChild: getData threw exception, skipped during reclaim
            // expiredChild: getData succeeded, expired → deleted
            verify(coordinator).deleteNode(fullPath(expiredChild));
            // Current instance creates new node
            verify(coordinator).createPersistentSequential(eq(NODE_PATH), anyString());
            assertEquals(3, result.getWorkerId());
        }
    }

    // ========================================================================
    // 可配置过期阈值
    // ========================================================================

    @Nested
    @DisplayName("可配置过期阈值")
    class ConfigurableThreshold {

        @Test
        @DisplayName("自定义阈值 60 秒 — 30 秒前的节点不被回收")
        void testCustomThresholdNotReclaim() throws Exception {
            when(leafProperties.getNodeExpiredThresholdMs()).thenReturn(60_000L);

            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String activeChild = childNode(IP, PORT, 6);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(activeChild))
                    .thenReturn(Collections.singletonList(activeChild));

            // 30 seconds ago — within 60s threshold
            when(coordinator.getData(fullPath(activeChild)))
                    .thenReturn(buildEndPointData(IP, PORT, System.currentTimeMillis() - 30_000));

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator, never()).deleteNode(anyString());
            assertEquals(6, result.getWorkerId());
        }

        @Test
        @DisplayName("自定义阈值 60 秒 — 90 秒前的节点被回收")
        void testCustomThresholdReclaim() throws Exception {
            when(leafProperties.getNodeExpiredThresholdMs()).thenReturn(60_000L);

            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String expiredChild = childNode("10.0.1.10", "8081", 6);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(expiredChild))
                    .thenReturn(Collections.emptyList());

            // 90 seconds ago — exceeds 60s threshold
            when(coordinator.getData(fullPath(expiredChild)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 90_000));

            String newPath = fullPath(childNode(IP, PORT, 7));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(newPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator).deleteNode(fullPath(expiredChild));
        }

        @Test
        @DisplayName("阈值配置为 null — 使用默认值 30 秒")
        void testDefaultThresholdWhenConfigNull() throws Exception {
            when(leafProperties.getNodeExpiredThresholdMs()).thenReturn(null);

            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String activeChild = childNode(IP, PORT, 8);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(activeChild))
                    .thenReturn(Collections.singletonList(activeChild));

            // 20 seconds ago — within default 30s threshold
            when(coordinator.getData(fullPath(activeChild)))
                    .thenReturn(buildEndPointData(IP, PORT, System.currentTimeMillis() - 20_000));

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator, never()).deleteNode(anyString());
            assertEquals(8, result.getWorkerId());
        }
    }

    // ========================================================================
    // 新实例加入
    // ========================================================================

    @Nested
    @DisplayName("新实例加入场景")
    class NewInstanceJoin {

        @Test
        @DisplayName("当前实例无对应节点 — 创建新节点分配 workerId")
        void testNewInstanceCreatesNewNode() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String otherChild = childNode("10.0.1.10", "8081", 0);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(otherChild))
                    .thenReturn(Collections.singletonList(otherChild));

            when(coordinator.getData(fullPath(otherChild)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 2000));

            String newPath = fullPath(childNode(IP, PORT, 1));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(newPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator).createPersistentSequential(eq(NODE_PATH), anyString());
            assertEquals(1, result.getWorkerId());
            verify(coordinator, never()).deleteNode(anyString());
        }

        @Test
        @DisplayName("回收过期节点后，新实例创建新节点")
        void testReclaimThenNewInstanceCreatesNode() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String expiredChild = childNode("10.0.1.10", "8081", 3);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(Collections.singletonList(expiredChild))
                    .thenReturn(Collections.emptyList());

            when(coordinator.getData(fullPath(expiredChild)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 60_000));

            String newPath = fullPath(childNode(IP, PORT, 4));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(newPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator).deleteNode(fullPath(expiredChild));
            verify(coordinator).createPersistentSequential(eq(NODE_PATH), anyString());
            assertEquals(4, result.getWorkerId());
        }
    }

    // ========================================================================
    // 协调器不可用 — 本地文件兜底
    // ========================================================================

    @Nested
    @DisplayName("协调器不可用场景")
    class CoordinatorUnavailable {

        @Test
        @DisplayName("协调器连接异常 — 降级到本地文件加载 workerId")
        void testFallbackToLocalFile() throws Exception {
            when(coordinator.checkExists(anyString()))
                    .thenThrow(new RuntimeException("etcd unavailable"));

            // When coordinator throws an exception, process() catches it and falls back
            // to loadWorkerIdByFile(). If a local file exists from a previous test run,
            // it will return a valid result; if not, it will throw ServerException.
            // Either way, the key behavior is that the exception is handled gracefully
            // rather than propagating up as an uncaught RuntimeException.
            CurrentWorkerVO result = snowflakeInitialize.process("order");
            // If we get here, the fallback to local file succeeded
            assertNotNull(result);
        }
    }

    // ========================================================================
    // 综合场景
    // ========================================================================

    @Nested
    @DisplayName("综合场景")
    class ComprehensiveScenarios {

        @Test
        @DisplayName("多节点混合 — 部分过期、部分存活、当前实例需新建")
        void testMixedNodesScenario() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String expiredChild = childNode("10.0.1.10", "8081", 0);
            String activeChild1 = childNode("10.0.1.11", "8082", 1);
            String activeChild2 = childNode("10.0.1.12", "8083", 2);

            List<String> beforeReclaim = Arrays.asList(expiredChild, activeChild1, activeChild2);
            List<String> afterReclaim = Arrays.asList(activeChild1, activeChild2);

            when(coordinator.getChildren(NODE_PATH))
                    .thenReturn(beforeReclaim)
                    .thenReturn(afterReclaim);

            when(coordinator.getData(fullPath(expiredChild)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 60_000));
            when(coordinator.getData(fullPath(activeChild1)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.11", "8082", System.currentTimeMillis() - 5000));
            when(coordinator.getData(fullPath(activeChild2)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.12", "8083", System.currentTimeMillis() - 8000));

            // Current instance not in active list — needs new node
            String newPath = fullPath(childNode(IP, PORT, 3));
            when(coordinator.createPersistentSequential(eq(NODE_PATH), anyString()))
                    .thenReturn(newPath);

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator).deleteNode(fullPath(expiredChild));
            verify(coordinator, never()).deleteNode(fullPath(activeChild1));
            verify(coordinator, never()).deleteNode(fullPath(activeChild2));
            verify(coordinator).createPersistentSequential(eq(NODE_PATH), anyString());
            assertEquals(3, result.getWorkerId());
        }

        @Test
        @DisplayName("所有节点都存活 — 无回收操作，复用当前实例 workerId")
        void testAllNodesActive() throws Exception {
            CoordinatorApi.CoordinatorStat stat = mockExistsStat();
            when(coordinator.checkExists(NODE_PATH)).thenReturn(stat);

            String activeChild1 = childNode("10.0.1.10", "8081", 0);
            String activeChild2 = childNode("10.0.1.11", "8082", 1);
            String activeChild3 = childNode(IP, PORT, 2);

            List<String> allActive = Arrays.asList(activeChild1, activeChild2, activeChild3);
            when(coordinator.getChildren(NODE_PATH)).thenReturn(allActive).thenReturn(allActive);

            when(coordinator.getData(fullPath(activeChild1)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.10", "8081", System.currentTimeMillis() - 2000));
            when(coordinator.getData(fullPath(activeChild2)))
                    .thenReturn(
                            buildEndPointData(
                                    "10.0.1.11", "8082", System.currentTimeMillis() - 5000));
            when(coordinator.getData(fullPath(activeChild3)))
                    .thenReturn(buildEndPointData(IP, PORT, System.currentTimeMillis() - 1000));

            CurrentWorkerVO result = snowflakeInitialize.process("order");

            assertNotNull(result);
            verify(coordinator, never()).deleteNode(anyString());
            assertEquals(2, result.getWorkerId());
            verify(coordinator, never()).createPersistentSequential(anyString(), anyString());
        }
    }
}
