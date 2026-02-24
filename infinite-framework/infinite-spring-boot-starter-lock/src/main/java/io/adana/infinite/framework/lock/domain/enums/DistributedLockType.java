package io.adana.infinite.framework.lock.domain.enums;

import io.adana.infinite.framework.lock.service.DistributedLockService;
import io.adana.infinite.framework.lock.service.EtcdLockServiceImpl;
import io.adana.infinite.framework.lock.service.RedisLockServiceImpl;
import io.adana.infinite.framework.lock.service.RedissonLockServiceImpl;
import io.adana.infinite.framework.lock.service.ZookeeperLockServiceImpl;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * 分布式锁类型枚举，提供友好的配置名称
 *
 * @author sakura
 * @datetime 2026-02-24
 */
@Getter
public enum DistributedLockType {

    /**
     * Redis 分布式锁实现
     */
    REDIS("redis", RedisLockServiceImpl.class),

    /**
     * Redisson 分布式锁实现
     */
    REDISSON("redisson", RedissonLockServiceImpl.class),

    /**
     * Zookeeper 分布式锁实现
     */
    ZOOKEEPER("zookeeper", ZookeeperLockServiceImpl.class),

    /**
     * Etcd 分布式锁实现
     */
    ETCD("etcd", EtcdLockServiceImpl.class);

    /**
     * 配置名称，用户友好的字符串
     */
    private final String name;

    /**
     * 对应的锁实现类
     */
    private final Class<? extends DistributedLockService<?>> serviceClass;

    /**
     * 类型与实现类的映射，用于快速查找
     */
    private static final Map<String, DistributedLockType> NAME_TO_TYPE_MAP = new HashMap<>();

    /**
     * 实现类与类型的映射，用于反向查找
     */
    private static final Map<Class<? extends DistributedLockService<?>>, DistributedLockType> CLASS_TO_TYPE_MAP = new HashMap<>();

    static {
        for (DistributedLockType type : values()) {
            NAME_TO_TYPE_MAP.put(type.name.toLowerCase(), type);
            CLASS_TO_TYPE_MAP.put(type.serviceClass, type);
        }
    }

    DistributedLockType(String name, Class<? extends DistributedLockService<?>> serviceClass) {
        this.name = name;
        this.serviceClass = serviceClass;
    }

    /**
     * 根据配置名称获取对应的锁类型
     *
     * @param name 配置名称（不区分大小写）
     * @return 对应的锁类型枚举，或 null 如果未找到
     */
    public static DistributedLockType fromName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        return NAME_TO_TYPE_MAP.get(name.trim().toLowerCase());
    }

    /**
     * 根据实现类获取对应的锁类型
     *
     * @param serviceClass 锁实现类
     * @return 对应的锁类型枚举，或 null 如果未找到
     */
    public static DistributedLockType fromClass(Class<? extends DistributedLockService<?>> serviceClass) {
        return CLASS_TO_TYPE_MAP.get(serviceClass);
    }

    /**
     * 检查是否支持某种配置名称
     *
     * @param name 配置名称
     * @return 是否支持
     */
    public static boolean supports(String name) {
        return fromName(name) != null;
    }
}
