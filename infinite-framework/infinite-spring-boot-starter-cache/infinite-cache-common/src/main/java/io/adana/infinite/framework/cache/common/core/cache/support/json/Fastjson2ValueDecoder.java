package io.adana.infinite.framework.cache.common.core.cache.support.json;

import com.alibaba.fastjson2.JSON;

import java.nio.charset.StandardCharsets;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 17:50
 * @version: 1.0
 */
public class Fastjson2ValueDecoder extends AbstractJsonValueDecoder {
    public static final Fastjson2ValueDecoder INSTANCE = new Fastjson2ValueDecoder(true);

    public Fastjson2ValueDecoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    protected Object parseObject(byte[] buffer, int index, int len, Class<?> clazz) {
        String s = new String(buffer, index, len, StandardCharsets.UTF_8);
        return JSON.parseObject(s, clazz);
    }

    @Override
    protected Object doDecode(byte[] buffer) throws Exception {
        // TODO
        return null;
    }
}
