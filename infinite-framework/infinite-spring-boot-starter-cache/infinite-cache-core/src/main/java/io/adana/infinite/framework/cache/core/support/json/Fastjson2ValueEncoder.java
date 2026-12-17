package io.adana.infinite.framework.cache.core.support.json;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;

/**
 * @author ywb
 * @date 2025-05-27 17:36
 * @version 1.0
 */
public class Fastjson2ValueEncoder extends AbstractJsonValueEncoder {

    public static final Fastjson2ValueEncoder INSTANCE = new Fastjson2ValueEncoder(true);

    public Fastjson2ValueEncoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    protected byte[] encodeSingleValue(Object value) {
        // FieldBased：按字段而非 getter 序列化。缓存需要完整保留对象状态——
        // 领域聚合的私有核心字段往往没有 setter，默认 bean 模式会在反序列化时静默丢失这些字段。
        return JSON.toJSONBytes(value, JSONWriter.Feature.FieldBased);
    }
}
