package io.adana.infinite.common.id.service;

import io.adana.infinite.common.id.IdGenerator;
import io.adana.infinite.common.id.api.DistributedIdApi;
import io.adana.infinite.common.id.domain.constant.LeafConstant;
import io.adana.infinite.common.id.exception.IdGenerationException;
import io.adana.infinite.common.id.factory.PropertyFactory;
import io.adana.infinite.common.id.snowflake.SnowflakeIdGenImpl;
import io.adana.infinite.common.web.exception.Asserts;
import io.adana.infinite.common.web.exception.BaseResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Properties;

/**
 * todo 批量生成id以及id缓存实现
 *
 * @author sakura
 */
@Slf4j
@RequiredArgsConstructor
@Service("SnowflakeService")
public class SnowflakeService implements DistributedIdApi {

    private final IdGenerator idGen;

    public SnowflakeService() {
        // 1. 加载配置文件进行配置文件解析

        Properties properties = PropertyFactory.getProperties();
        // 判断是否开启snowflake模式
        boolean flag = Boolean.parseBoolean(properties.getProperty(LeafConstant.LEAF_SNOWFLAKE_ENABLE, "true"));
        Asserts.isTrue(flag).throwException(IdGenerationException.SNOWFLAKE_MODE_ENABLE_ERROR);
        // 创建snowflake模式ID生成器
        String zkAddress = properties.getProperty(LeafConstant.LEAF_SNOWFLAKE_ZK_ADDRESS);
        int port = Integer.parseInt(properties.getProperty(LeafConstant.LEAF_SNOWFLAKE_PORT));
        idGen = new SnowflakeIdGenImpl(zkAddress, port);
    }

    @Override
    public BaseResponse<String> getNextId(String key) {
        return getNextId(null, key);
    }

    @Override
    public BaseResponse<List<String>> getNextId(String key, Long count) {
        return getNextId(null, key, count);
    }

    @Override
    public BaseResponse<String> getNextId(String prefix, String key) {
        checkSnowflakeMode(key);
        return idGen.getNextId(prefix, key);
    }

    @Override
    public BaseResponse<List<String>> getNextId(String prefix, String key, Long count) {
        checkSnowflakeMode(key);
        return idGen.getNextId(prefix, key, count);
    }

    /**
     * check the configuration of snowflake is valid or not.
     *
     * @param key the business's tag.
     */
    private void checkSnowflakeMode(String key) {
        Asserts.isTrue(StringUtils.isNotBlank(key)).throwException(IdGenerationException.KEY_NOT_BE_EMPTY);

    }
}
