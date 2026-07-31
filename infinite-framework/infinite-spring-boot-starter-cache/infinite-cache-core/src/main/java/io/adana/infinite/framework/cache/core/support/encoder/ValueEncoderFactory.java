package io.adana.infinite.framework.cache.core.support.encoder;

import io.adana.infinite.framework.cache.core.constant.SerialPolicy;
import io.adana.infinite.framework.cache.core.support.java.JavaValueEncoder;
import io.adana.infinite.framework.cache.core.support.json.Fastjson2ValueEncoder;
import io.adana.infinite.framework.cache.core.support.kryo.KryoValueEncoder;
import io.adana.infinite.framework.cache.core.support.kryo5.Kryo5ValueEncoder;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Factory for creating {@link AbstractValueEncoder} instances based on serialization type.
 *
 * <p>Maintains a registry of encoder creators keyed by serialization type identifier (e.g.
 * {@link SerialPolicy#JAVA}, {@link SerialPolicy#KRYO}, {@link SerialPolicy#KRYO5},
 * {@link SerialPolicy#FASTJSON2}). Built-in encoders are registered at construction time;
 * additional encoders can be added at runtime via {@link #registerEncoder(String, Function)}.
 *
 * <p>This factory is a singleton accessed through {@link #getInstance()}. It is typically used by
 * cache infrastructure that needs to serialize cache values before writing them to an external store
 * (e.g. Redis). The corresponding decode side is handled by {@code ValueDecoderFactory}.
 *
 * @author stanley
 * @date 2025-05-27 17:30
 * @version 1.0
 * @see AbstractValueEncoder
 * @see SerialPolicy
 */
public class ValueEncoderFactory {
    private static final ValueEncoderFactory INSTANCE = new ValueEncoderFactory();

    private final Map<String, Function<Boolean, AbstractValueEncoder>> encoderCreators =
            new HashMap<>();

    private ValueEncoderFactory() {
        // Register built-in encoder creators
        registerEncoder(SerialPolicy.JAVA, JavaValueEncoder::new);
        registerEncoder(SerialPolicy.KRYO, KryoValueEncoder::new);
        registerEncoder(SerialPolicy.KRYO5, Kryo5ValueEncoder::new);
        registerEncoder(SerialPolicy.FASTJSON2, Fastjson2ValueEncoder::new);
    }

    public static ValueEncoderFactory getInstance() {
        return INSTANCE;
    }

    /** Registers an encoder creator function for the given serialization type. */
    public void registerEncoder(String type, Function<Boolean, AbstractValueEncoder> creator) {
        encoderCreators.put(type, creator);
    }

    /** Creates an encoder instance for the given serialization type. */
    public AbstractValueEncoder createEncoder(String type, boolean useIdentityNumber) {
        Function<Boolean, AbstractValueEncoder> creator = encoderCreators.get(type);
        if (creator == null) {
            throw new IllegalArgumentException("Unknown encoder type: " + type);
        }
        return creator.apply(useIdentityNumber);
    }

    /** Returns a {@link JavaValueEncoder} instance. */
    public JavaValueEncoder getJavaEncoder(boolean useIdentityNumber) {
        return (JavaValueEncoder) createEncoder(SerialPolicy.JAVA, useIdentityNumber);
    }

    /** Returns a {@link KryoValueEncoder} instance. */
    public KryoValueEncoder getKryoEncoder(boolean useIdentityNumber) {
        return (KryoValueEncoder) createEncoder(SerialPolicy.KRYO, useIdentityNumber);
    }

    /** Returns a {@link Kryo5ValueEncoder} instance. */
    public Kryo5ValueEncoder getKryo5Encoder(boolean useIdentityNumber) {
        return (Kryo5ValueEncoder) createEncoder(SerialPolicy.KRYO5, useIdentityNumber);
    }

    /** Returns a {@link Fastjson2ValueEncoder} instance. */
    public Fastjson2ValueEncoder getFastjson2Encoder(boolean useIdentityNumber) {
        return (Fastjson2ValueEncoder) createEncoder(SerialPolicy.FASTJSON2, useIdentityNumber);
    }
}
