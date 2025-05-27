package io.adana.infinite.framework.cache.common.config.domain;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * @author ywb
 * @description:
 * @datetime 2025-04-23 17:27
 * @version: 1.0
 */
@Setter
@Getter
public class EmbeddedCacheProperties {

    private long expireAfterWrite = CacheConstant.DEFAULT_EXPIRE * 1000L;

    private long expireAfterAccess = 0;

    private int limit = CacheConstant.DEFAULT_LOCAL_LIMIT;

    private String keyConvertor;

    // todo
}
