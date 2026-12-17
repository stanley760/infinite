package io.adana.infinite.framework.cache.core.support.json;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONReader;
import java.nio.charset.StandardCharsets;

/**
 * @author stanley
 * @date 2025-05-27 17:50
 * @version 1.0
 */
public class Fastjson2ValueDecoder extends AbstractJsonValueDecoder {
    public static final Fastjson2ValueDecoder INSTANCE = new Fastjson2ValueDecoder(true);

    public Fastjson2ValueDecoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    protected Object parseObject(byte[] buffer, int index, int len, Class<?> clazz) {
        String s = new String(buffer, index, len, StandardCharsets.UTF_8);
        // 与编码端 FieldBased 对应：按字段反序列化，私有字段无 setter 也能完整还原
        return JSON.parseObject(s, clazz, JSONReader.Feature.FieldBased);
    }
}
