package io.adana.infinite.framework.cache.common.core.cache.support.json;

import com.alibaba.fastjson2.JSON;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-27 17:36
 * @version: 1.0
 */
public class Fastjson2ValueEncoder extends AbstractJsonValueEncoder {

    public static final Fastjson2ValueEncoder INSTANCE = new Fastjson2ValueEncoder(true);

    public Fastjson2ValueEncoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    protected byte[] encodeSingleValue(Object value) {
        return JSON.toJSONBytes(value);
    }
}
