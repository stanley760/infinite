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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

/**
 * Snowflake ID Generator (Meituan Leaf Style)
 *
 * <p>采用 synchronized 同步实现，符合美团 Leaf Snowflake 算法规范 ID结构: |--- 41 bits timestamp ---|--- 10 bits
 * workerId ---|--- 12 bits sequence ---|
 *
 * @author sakura
 */
@Slf4j
@RequiredArgsConstructor
public class SnowflakeIdGenerator implements IdGenerator {

    private final LeafProperties leafProperties;

    private final SnowflakeInitialize initialize;

    /** 缓存 workerId 对应的配置信息，避免每次生成 ID 时都加载 */
    private final ConcurrentMap<String, WorkerConfig> workerConfigCache = new ConcurrentHashMap<>();

    /** Thu Nov 04 2010 09:42:54 GMT+0800 (中国标准时间) 美团 Leaf Snowflake 的默认起始时间戳 */
    private static final long TWEPOCH = 1288834974657L;

    /** Worker配置，包含workerId和相关状态信息 */
    private static class WorkerConfig {
        final long workerId;
        long lastTimestamp = -1L;
        long sequence = 0L;

        WorkerConfig(long workerId) {
            this.workerId = workerId;
        }
    }

    /**
     * 加载并缓存 worker 配置
     *
     * @param key 键名
     * @return WorkerConfig
     */
    private WorkerConfig getWorkerConfig(String key) {
        return workerConfigCache.computeIfAbsent(
                key,
                k -> {
                    // 判断是否开启 snowflake 模式
                    Asserts.isTrue(leafProperties.getSnowflakeEnable())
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
        return PropertiesResponseVO.builder().twepoch(TWEPOCH).workerId(workerId).build();
    }

    /**
     * 生成下一个 ID（synchronized 同步实现）
     *
     * @param prefix 前缀
     * @param key 键名
     * @return BaseResponse<String>
     */
    @Override
    public synchronized BaseResponse<String> getNextId(String prefix, String key) {
        WorkerConfig config = getWorkerConfig(key);
        long id = nextId(config);
        return new BaseResponse<>(
                ResultCodeEnum.RESULT_OK,
                StringUtils.defaultIfBlank(prefix, StringUtils.EMPTY) + id);
    }

    /**
     * 生成下一个 ID（美团 Leaf 风格实现）
     *
     * @param config Worker配置
     * @return 生成的ID
     */
    private long nextId(WorkerConfig config) {
        long timestamp = timeGen();

        // 处理时钟回拨
        if (timestamp < config.lastTimestamp) {
            long offset = config.lastTimestamp - timestamp;
            if (offset <= LeafConstant.DEFAULT_OFFSET) {
                try {
                    wait(offset << 1);
                    timestamp = timeGen();
                    if (timestamp < config.lastTimestamp) {
                        throw new ServerException("Clock moved backwards. Refusing to generate id");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new ServerException("Clock backward wait interrupted");
                }
            } else {
                throw new ServerException("Clock moved backwards. Refusing to generate id");
            }
        }

        if (config.lastTimestamp == timestamp) {
            // 同一毫秒内，序列号自增（保持 Snowflake 趋势递增特性）
            config.sequence = (config.sequence + 1) & LeafConstant.SEQUENCE_MASK;
            if (config.sequence == 0) {
                // 序列号溢出，等待下一毫秒
                timestamp = tilNextMillis(config.lastTimestamp);
            }
        } else {
            // 新的毫秒，序列号随机初始化（提供一定的随机性）
            config.sequence = ThreadLocalRandom.current().nextInt(100);
        }

        config.lastTimestamp = timestamp;
        return assembleId(timestamp, config.workerId, config.sequence);
    }

    /**
     * 批量生成 ID（synchronized 同步实现）
     *
     * @param prefix 前缀
     * @param key 键名
     * @param count 数量
     * @return BaseResponse<List<String>>
     */
    @Override
    public synchronized BaseResponse<List<String>> getNextId(String prefix, String key, int count) {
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
     * 获取当前时间戳
     *
     * @return 当前时间戳（毫秒）
     */
    private long timeGen() {
        return System.currentTimeMillis();
    }

    /**
     * 组装 ID
     *
     * @param timestamp 时间戳
     * @param workerId workerId
     * @param sequence 序列号
     * @return 组装后的ID
     */
    private long assembleId(long timestamp, long workerId, long sequence) {
        return ((timestamp - TWEPOCH) << LeafConstant.TIMESTAMP_LEFT_SHIFT)
                | (workerId << LeafConstant.WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 等待下一毫秒
     *
     * @param lastTimestamp 上次时间戳
     * @return 下一毫秒的时间戳
     */
    private long tilNextMillis(long lastTimestamp) {
        long timestamp = timeGen();
        while (timestamp <= lastTimestamp) {
            timestamp = timeGen();
        }
        return timestamp;
    }
}
