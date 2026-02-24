package io.adana.infinite.framework.cache.common.core.support.message;

import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-28 14:10
 * @version: 1.0
 */
@Getter
@Setter
public class CacheMessage {

    public static final int TYPE_PUT = 1;
    public static final int TYPE_PUT_ALL = 2;
    public static final int TYPE_REMOVE = 3;
    public static final int TYPE_REMOVE_ALL = 4;

    private String sourceId;

    private String group;

    private String cacheName;

    private int type;

    private Object[] keys;

    /**
     * this field is reserved.
     */
    private Object[] values;
}
