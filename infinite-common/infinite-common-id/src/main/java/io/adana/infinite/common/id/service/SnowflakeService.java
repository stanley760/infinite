package io.adana.infinite.common.id.service;

import io.adana.infinite.common.id.IdGenerator;
import io.adana.infinite.common.id.api.DistributedIdApi;
import io.adana.infinite.common.id.domain.constant.LeafConstant;
import io.adana.infinite.common.id.exception.IdGenerationException;
import io.adana.infinite.common.id.factory.PropertyFactory;
import io.adana.infinite.common.id.snowflake.SnowflakeIdGenImpl;
import io.adana.infinite.common.web.exception.Asserts;
import io.adana.infinite.common.web.exception.BaseResponse;
import io.adana.infinite.common.web.exception.ServerException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Properties;

/**
 * todo 批量生成id以及id缓存实现
 * @author sakura
 */
@Slf4j
@Service("SnowflakeService")
public class SnowflakeService implements DistributedIdApi {

    private IdGenerator idGen;

    public SnowflakeService() throws ServerException {
        // 1. 加载配置文件进行配置文件解析

        Properties properties = PropertyFactory.getProperties();
        // 判断是否开启snowflake模式
        boolean flag = Boolean.parseBoolean(properties.getProperty(LeafConstant.LEAF_SNOWFLAKE_ENABLE, "true"));
        if (flag) {
            // 创建snowflake模式ID生成器
            String zkAddress = properties.getProperty(LeafConstant.LEAF_SNOWFLAKE_ZK_ADDRESS);
            int port = Integer.parseInt(properties.getProperty(LeafConstant.LEAF_SNOWFLAKE_PORT));
            idGen = new SnowflakeIdGenImpl(zkAddress, port);
        } else {
            // TODO 这里应该改为号段模式而不是直接返回0处理

        }
    }

    @Override
    public BaseResponse<String> getNextId(String key) {
        Asserts.isTrue(StringUtils.isNotBlank(key)).throwException(IdGenerationException.KEY_NOT_BE_EMPTY);
        return idGen.getNextId(key);
    }

    @Override
    public BaseResponse<List<String>> getNextId(String key, Long count) {
        // TODO
        return null;
    }
}
