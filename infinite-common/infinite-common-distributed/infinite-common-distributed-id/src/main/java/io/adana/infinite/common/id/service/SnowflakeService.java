package io.adana.infinite.common.id.service;

import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.id.IdGenerator;
import io.adana.infinite.common.id.api.DistributedIdApi;
import io.adana.infinite.common.id.exception.DistributedIdException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * todo 批量生成id以及id缓存实现
 *
 * @author sakura
 */
@Slf4j
@Service("SnowflakeService")
public class SnowflakeService implements DistributedIdApi {

    @Autowired
    @Qualifier("snowflakeIdGenImpl")
    private IdGenerator idGen;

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
        Asserts.isTrue(StringUtils.isNotBlank(key)).throwException(DistributedIdException.KEY_NOT_BE_EMPTY);

    }
}
