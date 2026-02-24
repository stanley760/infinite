package io.adana.infinite.framework.cache.jedis.executor;

import io.adana.infinite.framework.cache.jedis.cache.JedisCache;
import io.adana.infinite.framework.cache.jedis.enums.CommandType;

/**
 * @author stanley
 * @version v1.0
 * @description defined some operations with redis using the client jedis.
 * @date 2025/06/09 22:49
 **/
public interface JedisCacheCommand {
    Object getCommands(JedisCache<?, ?> cache, CommandType type);
}
