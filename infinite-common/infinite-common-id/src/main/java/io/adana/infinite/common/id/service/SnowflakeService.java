package io.adana.infinite.common.id.service;

import io.adana.infinite.common.id.api.DistributedIdApi;
import io.adana.infinite.common.id.domain.constant.IdConstant;
import io.adana.infinite.common.web.exception.BaseResponse;
import io.adana.infinite.common.web.exception.ServerException;
import io.adana.infinite.common.id.snowflake.PropertyFactory;
import io.adana.infinite.common.id.snowflake.SnowflakeIdGenImpl;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Properties;

/**
 * todo 批量生成id以及id缓存实现
 * @author sakura
 */
@Service("SnowflakeService")
public class SnowflakeService implements DistributedIdApi {
    private final Logger logger = LoggerFactory.getLogger(SnowflakeService.class);

    private IdGenerator idGen;

    public SnowflakeService() throws ServerException {
        // 1. 加载配置文件进行配置文件解析

        Properties properties = PropertyFactory.getProperties();
        // 判断是否开启snowflake模式
        boolean flag = Boolean.parseBoolean(properties.getProperty(IdConstant.LEAF_SNOWFLAKE_ENABLE, "true"));
        if (flag) {
            // 创建snowflake模式ID生成器
            String zkAddress = properties.getProperty(IdConstant.LEAF_SNOWFLAKE_ZK_ADDRESS);
            int port = Integer.parseInt(properties.getProperty(IdConstant.LEAF_SNOWFLAKE_PORT));
            idGen = new SnowflakeIdGenImpl(zkAddress, port);
        } else {
            // TODO 这里应该改为号段模式而不是直接返回0处理

            logger.info("Zero ID Gen Service Init Successfully");
        }
    }

    @Override
    public BaseResponse<String> getId(String key) {
        if (StringUtils.isBlank(key)) {
            throw new ServerException("key must be a valid data.");
        }
        return idGen.nextId(key);
    }
}
