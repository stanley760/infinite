package io.adana.infinite.common.web.service;

import io.adana.infinite.common.web.api.DistributedIdApi;
import io.adana.infinite.common.web.domain.consts.IdConstant;
import io.adana.infinite.common.web.exception.BaseResponse;
import io.adana.infinite.common.web.exception.ServerException;
import io.adana.infinite.common.web.snowflake.PropertyFactory;
import io.adana.infinite.common.web.snowflake.SnowflakeIDGenImpl;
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

    private final IdGen idGen;

    public SnowflakeService() throws ServerException {
        Properties properties = PropertyFactory.getProperties();
        boolean flag = Boolean.parseBoolean(properties.getProperty(IdConstant.LEAF_SNOWFLAKE_ENABLE, "true"));
        if (flag) {
            String zkAddress = properties.getProperty(IdConstant.LEAF_SNOWFLAKE_ZK_ADDRESS);
            int port = Integer.parseInt(properties.getProperty(IdConstant.LEAF_SNOWFLAKE_PORT));
            idGen = new SnowflakeIDGenImpl(zkAddress, port);
            if (idGen.init()) {
                logger.info("Snowflake Service Init Successfully");
            } else {
                throw new ServerException("Snowflake Service Init Fail");
            }
        } else {
            idGen = new ZeroIdGen();
            logger.info("Zero ID Gen Service Init Successfully");
        }
    }

    @Override
    public BaseResponse<Object> getId(String key) {
        if (StringUtils.isBlank(key)) {
            throw new ServerException("key must be a valid data.");
        }
        return idGen.get(key);
    }
}
