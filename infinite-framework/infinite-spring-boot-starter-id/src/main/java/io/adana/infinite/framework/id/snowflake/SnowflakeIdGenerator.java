package io.adana.infinite.framework.id.snowflake;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.domain.constant.LeafConstant;
import io.adana.infinite.framework.id.domain.snowflake.vo.PropertiesResponseVO;
import io.adana.infinite.framework.id.exception.DistributedIdException;
import io.adana.infinite.framework.id.service.IdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

/**
 * Snowflake ID Generator (Optimized for High Concurrency)
 * <p>
 * 采用基于 CAS（Compare-And-Swap）的无锁实现，符合美团 Leaf Snowflake 算法规范
 * </p>
 * ID结构:
 * |--- 41 bits timestamp ---|--- 10 bits workerId ---|--- 12 bits sequence ---|
 *
 * @author sakura
 */
@Slf4j
@RequiredArgsConstructor
public class SnowflakeIdGenerator implements IdGenerator {

    private final LeafProperties leafProperties;

    private final SnowflakeInitialize initialize;

    /**
     * 缓存 workerId 对应的配置信息，避免每次生成 ID 时都加载
     */
    private final ConcurrentMap<String, WorkerConfig> workerConfigCache = new ConcurrentHashMap<>();

    /**
     * Thu Nov 04 2010 09:42:54 GMT+0800 (中国标准时间)
     * 美团 Leaf Snowflake 的默认起始时间戳
     */
    private static final long TWEPOCH = 1288834974657L;

    /**
     * Worker配置，包含workerId和相关状态信息
     */
    private static class WorkerConfig {
        final long workerId;
        final AtomicReference<IdState> state;

        WorkerConfig(long workerId) {
            this.workerId = workerId;
            this.state = new AtomicReference<>(new IdState(-1L, 0L));
        }
    }

    /**
         * ID 状态，包含时间戳和序列号
         * 使用不可变对象保证线程安全
         */
        private record IdState(long timestamp, long sequence) {
    }

    /**
     * 加载并缓存 worker 配置
     *
     * @param key 键名
     * @return WorkerConfig
     */
    private WorkerConfig getWorkerConfig(String key) {
        return workerConfigCache.computeIfAbsent(key, k -> {
            // 判断是否开启 snowflake 模式
            Asserts.isTrue(leafProperties.getSegmentEnable())
                    .throwException(DistributedIdException.SNOWFLAKE_MODE_ENABLE_ERROR);

            long current = System.currentTimeMillis();
            Asserts.isTrue(current > TWEPOCH)
                    .throwException(DistributedIdException.TWEPOCH_BEHIND_CURRENT_TIME);

            // 从协调获取 workerId
            PropertiesResponseVO responseVO = loadProperties(key);
            long workerId = responseVO.getWorkerId();
            log.info("Snowflake worker initialized with workerId: {}", workerId);

            Asserts.isTrue(workerId >= 0 && workerId <= LeafConstant.MAX_WORKER_ID)
                    .throwException(DistributedIdException.WORKER_ID_VALUE_RANGE_OUTSIDE);

            return new WorkerConfig(workerId);
        });
    }

    /**
     * 加载属性获取 workerId
     *
     * @param key 键名
     * @return PropertiesResponseVO
     */
    private PropertiesResponseVO loadProperties(String key) {
        var workerVO = initialize.process(key);
        long workerId = workerVO.getWorkerId();
        return PropertiesResponseVO.builder()
                .twepoch(TWEPOCH)
                .workerId(workerId)
                .build();
    }

    /**
     * 生成下一个 ID（无锁实现）
     *
     * @param prefix 前缀
     * @param key    键名
     * @return BaseResponse<String>
     */
    @Override
    public BaseResponse<String> getNextId(String prefix, String key) {
        WorkerConfig config = getWorkerConfig(key);
        long id = nextId(config);
        return new BaseResponse<>(ResultCodeEnum.RESULT_OK,
                StringUtils.defaultIfBlank(prefix, StringUtils.EMPTY) + id);
    }

    /**
     * 等待有效的时间戳（处理时钟回拨）
     *
     * @param config Worker配置
     * @return 有效的时间戳
     */
    private long waitForValidTimestamp(WorkerConfig config) {
        long currentTimestamp = System.currentTimeMillis();
        IdState currentState = config.state.get();

        if (currentTimestamp < currentState.timestamp) {
            long offset = currentState.timestamp - currentTimestamp;
            if (offset <= LeafConstant.DEFAULT_OFFSET) {
                // 使用 LockSupport.parkNanos 替代 Thread.sleep，更轻量高效
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(offset));
                return System.currentTimeMillis();
            } else {
                throw new ServerException("Clock moved backwards. Refusing to generate id");
            }
        }

        return currentTimestamp;
    }

    /**
     * 使用 CAS 方式生成下一个 ID
     *
     * @param config Worker配置
     * @return 生成的ID
     */
    private long nextId(WorkerConfig config) {
        // 先处理时钟回拨，避免在 CAS 循环中阻塞
        long currentTimestamp = waitForValidTimestamp(config);

        while (true) {
            IdState currentState = config.state.get();

            // 再次检查时钟（防止并发情况下的回拨）
            if (currentTimestamp < currentState.timestamp) {
                currentTimestamp = waitForValidTimestamp(config);
                continue;
            }

            if (currentTimestamp == currentState.timestamp) {
                // 同一毫秒，序列号自增
                long nextSequence = (currentState.sequence + 1) & LeafConstant.SEQUENCE_MASK;

                if (nextSequence == 0) {
                    // 序列号溢出，等待下一毫秒
                    currentTimestamp = tilNextMillis(currentTimestamp);
                    long initialSequence = ThreadLocalRandom.current().nextInt(100);
                    IdState newState = new IdState(currentTimestamp, initialSequence);
                    if (config.state.compareAndSet(currentState, newState)) {
                        return assembleId(currentTimestamp, config.workerId, initialSequence);
                    }
                    continue;
                }

                IdState newState = new IdState(currentTimestamp, nextSequence);
                if (config.state.compareAndSet(currentState, newState)) {
                    return assembleId(currentTimestamp, config.workerId, nextSequence);
                }
                // CAS 失败，重试
            } else {
                // 新的毫秒，重置序列号
                long initialSequence = ThreadLocalRandom.current().nextInt(100);
                IdState newState = new IdState(currentTimestamp, initialSequence);
                if (config.state.compareAndSet(currentState, newState)) {
                    return assembleId(currentTimestamp, config.workerId, initialSequence);
                }
                // CAS 失败，重试
            }
        }
    }

    /**
     * 批量生成 ID（优化版，减少锁竞争）
     *
     * @param prefix 前缀
     * @param key    键名
     * @param count  数量
     * @return BaseResponse<List<String>>
     */
    @Override
    public BaseResponse<List<String>> getNextId(String prefix, String key, int count) {
        Asserts.isTrue(count > 0 && count <= LeafConstant.MAX_BATCH_SIZE)
                .throwException(DistributedIdException.BATCH_SIZE_OUT_OF_RANGE);

        WorkerConfig config = getWorkerConfig(key);
        List<String> ids = new ArrayList<>(count);

        for (int i = 0; i < count; i++) {
            long id = nextId(config);
            ids.add(StringUtils.defaultIfBlank(prefix, StringUtils.EMPTY) + id);
        }

        Asserts.isFalse(CollectionUtils.isEmpty(ids))
                .throwException(DistributedIdException.ID_GENERATION_ERROR);

        return BaseResponse.success(ids);
    }

    /**
     * 组装 ID
     *
     * @param timestamp 时间戳
     * @param workerId  workerId
     * @param sequence  序列号
     * @return 组装后的ID
     */
    private long assembleId(long timestamp, long workerId, long sequence) {
        return ((timestamp - TWEPOCH) << LeafConstant.TIMESTAMP_LEFT_SHIFT)
                | (workerId << LeafConstant.WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 返回下一个最新的时间戳（优化版，避免 CPU 空转）
     *
     * @param lastTimestamp 当前最新时间戳
     * @return 下一个时间戳
     */
    private long tilNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        if (timestamp <= lastTimestamp) {
            // 计算需要等待的时间（至少等待到下一毫秒）
            long waitTime = lastTimestamp - timestamp + 1;
            // 使用 LockSupport.parkNanos 精确等待，避免 CPU 空转
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(waitTime));
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
