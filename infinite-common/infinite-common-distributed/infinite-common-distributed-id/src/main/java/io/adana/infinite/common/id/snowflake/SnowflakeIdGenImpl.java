package io.adana.infinite.common.id.snowflake;

import io.adana.infinite.common.dependencies.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.utils.IpUtil;
import io.adana.infinite.common.dependencies.utils.Json2ObjectUtil;
import io.adana.infinite.common.id.IdGenerator;
import io.adana.infinite.common.id.domain.LeafProperties;
import io.adana.infinite.common.id.domain.constant.LeafConstant;
import io.adana.infinite.common.id.domain.snowflake.vo.PropertiesResponseVO;
import io.adana.infinite.common.id.exception.IdGenerationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * @author sakura
 */
@Slf4j
@RequiredArgsConstructor
@Service("snowflakeIdGenImpl")
public class SnowflakeIdGenImpl implements IdGenerator {

    private final LeafProperties leafProperties;

    private static final long WORKER_ID_BITS = 10L;
    /**
     * 最大能够分配的workerId =1023
     */
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    private static final long SEQUENCE_BITS = 12L;
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    private static final Random RANDOM = new Random();

    private PropertiesResponseVO loadProperties(String key) {
        // 判断是否开启snowflake模式
        Asserts.isTrue(leafProperties.getSegmentEnable()).throwException(IdGenerationException.SNOWFLAKE_MODE_ENABLE_ERROR);
        // 获取zk服务器节点地址
        String zkAddress = leafProperties.getAddress();
        // 获取zk服务节点端口
        String port =leafProperties.getPort();

        //Thu Nov 04 2010 09:42:54 GMT+0800 (中国标准时间)
        long twepoch = 1288834974657L;
        Asserts.isTrue(timeGen() > twepoch).throwException(IdGenerationException.TWEPOCH_BEHIND_CURRENT_TIME);
        // 获取当前服务器ip地址
        final String ip = IpUtil.getIp();
        SnowflakeZookeeperHolder holder = new SnowflakeZookeeperHolder(ip, port, zkAddress, leafProperties);
        log.info("twepoch:{} ,ip:{} ,zkAddress:{} port:{}", twepoch, ip, zkAddress, port);
        Boolean initFlag = holder.init(key);
        Asserts.isTrue(initFlag).throwException(IdGenerationException.ID_GENERATOR_INIT_ERROR);

        long workerId = holder.getWorkerId();
        log.info("start success use zk workerid-{}", workerId);

        Asserts.isFalse(workerId >= 0 && workerId <= MAX_WORKER_ID).throwException(IdGenerationException.WORKER_ID_VALUE_RANGE_OUTSIDE);

        return PropertiesResponseVO.builder()
                .twepoch(twepoch)
                .workerId(workerId)
                .build();
    }

    /**
     * 根据key生成对应的id
     *
     * @param prefix 前缀
     * @param key 键名
     * @return {@link BaseResponse<String>}
     */
    @Override
    public synchronized BaseResponse<String> getNextId(String prefix, String key) {
        PropertiesResponseVO responseVO = loadProperties(key);
        long twepoch = responseVO.getTwepoch();
        long workerId = responseVO.getWorkerId();
        long timestamp = timeGen();
        // 1.当前时间戳 < 最新的时间戳时
        if (timestamp < lastTimestamp) {
            long offset = lastTimestamp - timestamp;

            while (offset <= LeafConstant.DEFAULT_OFFSET) {
                try {
                    offset <<= 1;
                    wait(offset);
                } catch (InterruptedException e) {
                    log.error("wait interrupted", e);
                    Thread.currentThread().interrupt();
                    return new BaseResponse<>(ResultCodeEnum.RESULT_ERROR, "wait interrupted.");
                } catch (Exception e) {
                    return new BaseResponse<>(ResultCodeEnum.RESULT_ERROR, "unknown exception occurred.");
                }
            }
            timestamp = timeGen();
            if (timestamp < lastTimestamp) {
                return new BaseResponse<>(ResultCodeEnum.RESULT_ERROR, "Clock moved backwards");
            }
        }


        // 2.当前时间戳 = 最新时间戳时
        if (lastTimestamp == timestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                //seq 为0的时候表示是下一毫秒时间开始对seq做随机
                sequence = RANDOM.nextInt(100);
                timestamp = tilNextMillis(lastTimestamp);
            }
        } else {
            //如果是新的ms开始
            sequence = RANDOM.nextInt(100);
        }
        lastTimestamp = timestamp;
        long id = ((timestamp - twepoch) << TIMESTAMP_LEFT_SHIFT) | (workerId << WORKER_ID_SHIFT) | sequence;
        return new BaseResponse<>(ResultCodeEnum.RESULT_OK, StringUtils.defaultIfBlank(prefix, Strings.EMPTY) + id);

    }

    /**
     * 根据键名和指定数量批量生成id
     *
     * @param prefix 前缀
     * @param key   键名
     * @param count 数量
     * @return {@link BaseResponse}
     */
    @Override
    public BaseResponse<List<String>> getNextId(String prefix,String key, Long count) {
        BaseResponse<String> nextId = getNextId(prefix,key);
        String idStr = Json2ObjectUtil.covert2Object(nextId, String.class);
        String regx = "[^0-9]";
        long firstId = Long.parseLong(idStr.replaceAll(regx, ""));
        List<String> list = new CopyOnWriteArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(prefix + (firstId + i));
        }
        Asserts.isFalse(CollectionUtils.isEmpty(list)).throwException(IdGenerationException.ID_GENERATION_ERROR);
        return BaseResponse.success(list);
    }

    /**
     * 返回下一个最新的时间戳
     *
     * @param lastTimestamp 当前最新时间戳
     * @return {@link java.lang.Long}
     */
    private long tilNextMillis(long lastTimestamp) {
        long timestamp = timeGen();
        while (timestamp <= lastTimestamp) {
            timestamp = timeGen();
        }
        return timestamp;
    }

    /**
     * 当前时间转化为时间戳
     *
     * @return {@link java.lang.Long}
     */
    private long timeGen() {
        return System.currentTimeMillis();
    }

}
