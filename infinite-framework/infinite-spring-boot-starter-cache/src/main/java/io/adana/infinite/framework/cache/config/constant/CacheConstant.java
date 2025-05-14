package io.adana.infinite.framework.cache.config.constant;

public interface CacheConstant {

    String PREFIX = "infinite.cache";

    /**
     * 数据源：本地缓存
     */
    String local = "local";
    /**
     * 数据源：redis、nosql等远程数据库
     */
    String remote = "remote";

    String type = "type";

    String caffeine = "caffeine";

    String jedis = "jedis";

    String lettuce = "lettuce";

    String redisson = "redisson";

    int DEFAULT_LOCAL_LIMIT = 100;

    /**
     * the default value of expiration.(30 days)
     */
    long DEFAULT_EXPIRE = 60 * 60 * 24 * 30L;

    boolean DEFAULT_CACHE_NULL_VALUE = false;
    String DEFAULT_SERIAL_POLICY = SerialPolicy.JAVA;
    boolean DEFAULT_MULTI = false;

    long DEFAULT_NO_EXPIRE = -1;
}
