package io.adana.infinite.framework.cache.common.core.constant;

import java.time.Duration;

/**
 * @author stanley
 */
public interface CacheConstant {

    String PREFIX = "infinite.cache";

    String DEFAULT_GROUP = "default";

    boolean DEFAULT_ENABLED = true;
    /**
     * 数据源：本地缓存
     */
    String LOCAL = "local";
    /**
     * 数据源：redis、nosql等远程数据库
     */
    String REMOTE = "remote";

    String TYPE = "type";

    String CAFFEINE = "caffeine";

    String LINKED_HASH_MAP = "linkedHashMap";

    String JEDIS = "jedis";

    String LETTUCE = "lettuce";

    String REDISSON = "redisson";

    String SPRING_DATA = "springdata";

    int DEFAULT_LOCAL_LIMIT = 100;

    /**
     * the default value of expiration.(30 days)
     */
    long DEFAULT_EXPIRE = 60 * 60 * 24 * 30L;

    boolean DEFAULT_CACHE_NULL_VALUE = false;
    String DEFAULT_SERIAL_POLICY = SerialPolicy.JAVA;
    boolean DEFAULT_MULTI = false;

    long DEFAULT_NO_EXPIRE = -1;

    Duration ASYNC_RESULT_TIMEOUT = Duration.ofMillis(1000);

    String UNDEFINED_STRING = "$$undefined$$";
    int UNDEFINED_INT = Integer.MIN_VALUE;
    long UNDEFINED_LONG = Long.MIN_VALUE;

    static boolean isUndefined(String value) {
        return UNDEFINED_STRING.equals(value);
    }

    static boolean isUndefined(int value) {
        return UNDEFINED_INT == value;
    }
}
