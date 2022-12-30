package io.adana.infinite.common.id.service.snowflake;

import io.adana.infinite.common.id.domain.constant.LeafConstant;
import io.adana.infinite.common.id.exception.IdGenerationException;
import io.adana.infinite.common.id.service.IdGenerator;
import io.adana.infinite.common.web.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.web.exception.Asserts;
import io.adana.infinite.common.web.exception.BaseResponse;
import io.adana.infinite.common.web.utils.IpUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;

/**
 * @author sakura
 */
public class SnowflakeIdGenImpl implements IdGenerator {

    private static final Logger LOGGER = LoggerFactory.getLogger(SnowflakeIdGenImpl.class);


    private final long twepoch;
    private static final long WORKER_ID_BITS = 10L;
    /**
     * 最大能够分配的workerid =1023
     */
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    private static final long SEQUENCE_BITS = 12L;
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);
    private final long workerId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;
    private static final Random RANDOM = new Random();

    public SnowflakeIdGenImpl(String zkAddress, int port) {
        //Thu Nov 04 2010 09:42:54 GMT+0800 (中国标准时间) 
        this(zkAddress, port, 1288834974657L);
    }

    /**
     * snowflake 生成id相关逻辑
     *
     * @param zkAddress zk地址
     * @param port      snowflake监听端口
     * @param twepoch   起始的时间戳
     */
    public SnowflakeIdGenImpl(String zkAddress, int port, long twepoch) {
        this.twepoch = twepoch;
        Asserts.isTrue(timeGen() > twepoch).throwException(IdGenerationException.TWEPOCH_BEHIND_CURRENT_TIME);

        final String ip = IpUtil.getIp();
        SnowflakeZookeeperHolder holder = new SnowflakeZookeeperHolder(ip, String.valueOf(port), zkAddress);
        LOGGER.info("twepoch:{} ,ip:{} ,zkAddress:{} port:{}", twepoch, ip, zkAddress, port);
        Boolean initFlag = holder.init();
        Asserts.isFalse(initFlag).throwException(IdGenerationException.ID_GENERATOR_INIT_ERROR);

        workerId = holder.getWorkerID();
        LOGGER.info("START SUCCESS USE ZK WORKERID-{}", workerId);

        Asserts.isTrue(workerId >= 0 && workerId <= MAX_WORKER_ID)
                .throwException(IdGenerationException.WORKER_ID_VALUE_RANGE_OUTSIDE);
    }

    @Override
    public synchronized BaseResponse<String> nextId(String key) {
        long timestamp = timeGen();
        if (timestamp < lastTimestamp) {
            long offset = lastTimestamp - timestamp;
            if (offset <= LeafConstant.DEFAULT_OFFSET) {
                try {
                    wait(offset << 1);
                    timestamp = timeGen();
                    if (timestamp < lastTimestamp) {
                        return new BaseResponse<>(ResultCodeEnum.RESULT_ERROR, "Clock moved backwards");
                    }
                } catch (Exception e) {
                    LOGGER.error("wait interrupted");
                    return new BaseResponse<>(ResultCodeEnum.RESULT_ERROR, "wait interrupted.");
                }
            } else {
                return new BaseResponse<>(ResultCodeEnum.RESULT_ERROR, "");
            }
        }
        if (lastTimestamp == timestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                //seq 为0的时候表示是下一毫秒时间开始对seq做随机
                sequence = RANDOM.nextInt(30);
                timestamp = tilNextMillis(lastTimestamp);
            }
        } else {
            //如果是新的ms开始
            sequence = RANDOM.nextInt(30);
        }
        lastTimestamp = timestamp;
        long id = ((timestamp - twepoch) << TIMESTAMP_LEFT_SHIFT) | (workerId << WORKER_ID_SHIFT) | sequence;
        return new BaseResponse<>(ResultCodeEnum.RESULT_OK, String.valueOf(id));

    }

    protected long tilNextMillis(long lastTimestamp) {
        long timestamp = timeGen();
        while (timestamp <= lastTimestamp) {
            timestamp = timeGen();
        }
        return timestamp;
    }

    protected long timeGen() {
        return System.currentTimeMillis();
    }

    public long getWorkerId() {
        return workerId;
    }

}
