package io.adana.infinite.framework.id.snowflake;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.json.Json2ObjectUtil;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.domain.constant.LeafConstant;
import io.adana.infinite.framework.id.domain.snowflake.vo.CurrentWorkerVO;
import io.adana.infinite.framework.id.domain.snowflake.vo.PropertiesResponseVO;
import io.adana.infinite.framework.id.exception.DistributedIdException;
import io.adana.infinite.framework.id.service.IdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.util.Strings;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * @author sakura
 */
@Slf4j
@RequiredArgsConstructor
@Service("snowflakeIdGenerator")
public class SnowflakeIdGenerator implements IdGenerator {

    private final LeafProperties leafProperties;

    private final SnowflakeInitialize initialize;

    /**
     * load some properties to generate distribute id
     *
     * @param key the special key.
     * @return {@link PropertiesResponseVO}
     */
    private PropertiesResponseVO loadProperties(String key) {
        // 判断是否开启snowflake模式
        Asserts.isTrue(leafProperties.getSegmentEnable()).throwException(DistributedIdException.SNOWFLAKE_MODE_ENABLE_ERROR);

        //Thu Nov 04 2010 09:42:54 GMT+0800 (中国标准时间)
        long twepoch = 1288834974657L;
        long current = System.currentTimeMillis();
        Asserts.isTrue(current > twepoch).throwException(DistributedIdException.TWEPOCH_BEHIND_CURRENT_TIME);
        CurrentWorkerVO workerVO = initialize.process(key);
        long workerId = workerVO.getWorkerId();
        log.info("start success use zk workerid-{}", workerId);

        Asserts.isTrue(workerId >= 0 && workerId <= LeafConstant.MAX_WORKER_ID).throwException(DistributedIdException.WORKER_ID_VALUE_RANGE_OUTSIDE);

        return PropertiesResponseVO.builder()
                .twepoch(twepoch)
                .workerId(workerId)
                .build();
    }

    /**
     * 根据key生成对应的id
     *
     * @param prefix 前缀
     * @param key    键名
     * @return {@link BaseResponse<String>}
     */
    @Override
    public synchronized BaseResponse<String> getNextId(String prefix, String key) {

        long lastTimestamp = -1L;
        PropertiesResponseVO responseVO = loadProperties(key);
        long twepoch = responseVO.getTwepoch();
        long workerId = responseVO.getWorkerId();
        long timestamp = System.currentTimeMillis();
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
            timestamp = System.currentTimeMillis();
            if (timestamp < lastTimestamp) {
                return new BaseResponse<>(ResultCodeEnum.RESULT_ERROR, "Clock moved backwards");
            }
        }

        long sequence = 0L;
        final Random random = new Random();
        // 2.当前时间戳 = 最新时间戳时
        if (lastTimestamp == timestamp) {
            sequence = (sequence + 1) & LeafConstant.SEQUENCE_MASK;
            if (sequence == 0) {
                //seq 为0的时候表示是下一毫秒时间开始对seq做随机
                sequence = random.nextInt(100);
                timestamp = tilNextMillis(lastTimestamp);
            }
        } else {
            //如果是新的ms开始
            sequence = random.nextInt(100);
        }
        long id = ((timestamp - twepoch) << LeafConstant.TIMESTAMP_LEFT_SHIFT) | (workerId << LeafConstant.WORKER_ID_SHIFT) | sequence;
        return new BaseResponse<>(ResultCodeEnum.RESULT_OK, StringUtils.defaultIfBlank(prefix, StringUtils.EMPTY) + id);

    }

    /**
     * 根据键名和指定数量批量生成id
     *
     * @param prefix 前缀
     * @param key    键名
     * @param count  数量
     * @return {@link BaseResponse}
     */
    @Override
    public BaseResponse<List<String>> getNextId(String prefix, String key, int count) {
        BaseResponse<String> nextId = getNextId(prefix, key);
        String idStr = Json2ObjectUtil.covert2Object(nextId, String.class);
        String regx = "[^0-9]";
        long firstId = Long.parseLong(idStr.replaceAll(regx, ""));
        List<String> list = new CopyOnWriteArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(Objects.toString(prefix, Strings.EMPTY) + (firstId + i));
        }
        Asserts.isFalse(CollectionUtils.isEmpty(list)).throwException(DistributedIdException.ID_GENERATION_ERROR);
        return BaseResponse.success(list);
    }

    /**
     * 返回下一个最新的时间戳
     *
     * @param lastTimestamp 当前最新时间戳
     * @return {@link java.lang.Long}
     */
    private long tilNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
