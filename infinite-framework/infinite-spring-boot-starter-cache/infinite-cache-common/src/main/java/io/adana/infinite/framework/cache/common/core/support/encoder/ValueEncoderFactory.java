package io.adana.infinite.framework.cache.common.core.support.encoder;

import io.adana.infinite.framework.cache.common.core.support.java.JavaValueEncoder;
import io.adana.infinite.framework.cache.common.core.support.kryo.KryoValueEncoder;
import io.adana.infinite.framework.cache.common.core.support.kryo5.Kryo5ValueEncoder;
import io.adana.infinite.framework.cache.common.core.constant.SerialPolicy;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * @author stanley
 * @description: TODO where is invoke this factory...
 * @datetime 2025-05-27 17:30
 * @version: 1.0
 */
public class ValueEncoderFactory {
    private static final ValueEncoderFactory INSTANCE = new ValueEncoderFactory();

    private final Map<String, Function<Boolean, AbstractValueEncoder>> encoderCreators = new HashMap<>();

    private ValueEncoderFactory() {
        // 注册默认的编码器创建函数
        registerEncoder(SerialPolicy.JAVA, JavaValueEncoder::new);
        registerEncoder(SerialPolicy.KRYO, KryoValueEncoder::new);
        registerEncoder(SerialPolicy.KRYO5, Kryo5ValueEncoder::new);
    }

    public static ValueEncoderFactory getInstance() {
        return INSTANCE;
    }

    /**
     * 注册编码器创建函数
     */
    public void registerEncoder(String type, Function<Boolean, AbstractValueEncoder> creator) {
        encoderCreators.put(type, creator);
    }

    /**
     * 创建编码器
     */
    public AbstractValueEncoder createEncoder(String type, boolean useIdentityNumber) {
        Function<Boolean, AbstractValueEncoder> creator = encoderCreators.get(type);
        if (creator == null) {
            throw new IllegalArgumentException("Unknown encoder type: " + type);
        }
        return creator.apply(useIdentityNumber);
    }

    /**
     * 获取默认的Java编码器实例
     */
    public JavaValueEncoder getJavaEncoder(boolean useIdentityNumber) {
        return (JavaValueEncoder) createEncoder(SerialPolicy.JAVA, useIdentityNumber);
    }

    /**
     * 获取默认的Kryo编码器实例
     */
    public KryoValueEncoder getKryoEncoder(boolean useIdentityNumber) {
        return (KryoValueEncoder) createEncoder(SerialPolicy.KRYO, useIdentityNumber);
    }

    /**
     * 获取默认的Kryo5编码器实例
     */
    public Kryo5ValueEncoder getKryo5Encoder(boolean useIdentityNumber) {
        return (Kryo5ValueEncoder) createEncoder(SerialPolicy.KRYO5, useIdentityNumber);
    }
}
