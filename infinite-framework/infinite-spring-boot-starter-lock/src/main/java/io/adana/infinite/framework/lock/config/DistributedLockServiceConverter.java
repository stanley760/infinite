package io.adana.infinite.framework.lock.config;

import io.adana.infinite.framework.lock.domain.enums.DistributedLockType;
import io.adana.infinite.framework.lock.service.DistributedLockService;
import org.springframework.core.convert.converter.Converter;

/**
 * 分布式锁服务类型转换器，支持将字符串配置转换为类类型 支持两种配置方式： 1. 简单名称方式：如 "redis"、"redisson"、"zookeeper"、"etcd" 2. 类路径方式：如
 * "io.adana.infinite.framework.lock.service.RedisLockServiceImpl"
 *
 * @author sakura
 * @date 2026-02-24
 */
public class DistributedLockServiceConverter
        implements Converter<String, Class<? extends DistributedLockService<?>>> {

    @Override
    public Class<? extends DistributedLockService<?>> convert(String source) {
        if (source == null || source.trim().isEmpty()) {
            return null;
        }

        String trimmedSource = source.trim();

        // 首先尝试从预定义的锁类型中查找（简单名称方式）
        DistributedLockType lockType = DistributedLockType.fromName(trimmedSource);
        if (lockType != null) {
            return lockType.getServiceClass();
        }

        // 如果未找到预定义类型，则尝试直接加载类（类路径方式）
        try {
            @SuppressWarnings("unchecked")
            Class<? extends DistributedLockService<?>> serviceClass =
                    (Class<? extends DistributedLockService<?>>) Class.forName(trimmedSource);
            return serviceClass;
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException(
                    "无法解析锁服务类型: "
                            + source
                            + "。请使用以下支持的类型名称: redis, redisson, zookeeper, etcd，"
                            + "或提供完整的类路径。",
                    e);
        } catch (ClassCastException e) {
            throw new IllegalArgumentException(
                    "配置的类 [" + source + "] 不是有效的 DistributedLockService 实现类。", e);
        }
    }
}
