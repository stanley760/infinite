package io.adana.infinite.framework.cache.common.core.cache.support.decoder;

import io.adana.infinite.framework.cache.common.core.cache.support.java.JavaValueDecoder;
import io.adana.infinite.framework.cache.common.core.cache.support.kryo.KryoValueDecoder;
import io.adana.infinite.framework.cache.common.core.cache.support.kryo5.Kryo5ValueDecoder;
import io.adana.infinite.framework.cache.common.core.cache.support.spring.SpringJavaValueDecoder;
import io.adana.infinite.framework.cache.common.core.constant.SerialPolicy;

import java.util.concurrent.ConcurrentHashMap;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 11:33
 * @version: 1.0
 */
public class DecoderMap {
    private static final DecoderMap INSTANCE = new DecoderMap();
    private final ConcurrentHashMap<Integer, DecoderFactory> decoderFactories = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, AbstractValueDecoder> decoderInstances = new ConcurrentHashMap<>();

    @FunctionalInterface
    public interface DecoderFactory {
        AbstractValueDecoder createDecoder();
    }

    private DecoderMap() {
        registerDefaultFactories();
    }

    public static DecoderMap defaultInstance() {
        return INSTANCE;
    }

    private void registerDefaultFactories() {
        registerFactory(SerialPolicy.IDENTITY_NUMBER_JAVA, DecoderMap::defaultJavaValueDecoder);
        registerFactory(SerialPolicy.IDENTITY_NUMBER_KRYO4, () -> KryoValueDecoder.INSTANCE);
        registerFactory(SerialPolicy.IDENTITY_NUMBER_KRYO5, () -> Kryo5ValueDecoder.INSTANCE);
    }

    public void registerFactory(int identityNumber, DecoderFactory factory) {
        decoderFactories.put(identityNumber, factory);
    }

    public AbstractValueDecoder getDecoder(int identityNumber) {
        return decoderInstances.computeIfAbsent(identityNumber, key -> {
            DecoderFactory factory = decoderFactories.get(key);
            return factory != null ? factory.createDecoder() : null;
        });
    }

    public void clearDecoders() {
        decoderInstances.clear();
    }

    public void clearFactories() {
        decoderFactories.clear();
        decoderInstances.clear();
    }

    public static JavaValueDecoder defaultJavaValueDecoder() {
        try {
            Class.forName("org.springframework.core.ConfigurableObjectInputStream");
            return SpringJavaValueDecoder.INSTANCE;
        } catch (ClassNotFoundException e) {
            return JavaValueDecoder.INSTANCE;
        }
    }
}
