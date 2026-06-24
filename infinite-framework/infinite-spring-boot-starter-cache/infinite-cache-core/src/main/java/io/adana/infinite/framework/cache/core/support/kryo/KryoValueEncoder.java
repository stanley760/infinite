package io.adana.infinite.framework.cache.core.support.kryo;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.serializers.CompatibleFieldSerializer;
import io.adana.infinite.framework.cache.core.constant.SerialPolicy;
import io.adana.infinite.framework.cache.core.support.encoder.AbstractValueEncoder;
import io.adana.infinite.framework.cache.core.support.encoder.EncoderContext;
import io.adana.infinite.framework.cache.core.util.ObjectPool;
import lombok.Getter;

/**
 * @author stanley
 * @description:
 * @date 2025-05-27 15:02
 * @version 1.0
 */
public class KryoValueEncoder extends AbstractValueEncoder {
    public static final KryoValueEncoder INSTANCE = new KryoValueEncoder(true);
    private static final int INIT_BUFFER_SIZE = 2048;

    // 对象池统一管理
    static final ObjectPool<KryoCache> kryoCacheObjectPool =
            new ObjectPool<>(
                    16,
                    new ObjectPool.ObjectFactory<KryoCache>() {
                        @Override
                        public KryoCache create() {
                            return new KryoCache();
                        }

                        @Override
                        public void reset(KryoCache obj) {
                            obj.getKryo().reset();
                            obj.getOutput().clear();
                        }
                    });

    @Getter
    public static class KryoCache {
        final Output output;
        final Kryo kryo;

        public KryoCache() {
            kryo = new Kryo();
            kryo.setDefaultSerializer(CompatibleFieldSerializer.class);
            byte[] buffer = new byte[INIT_BUFFER_SIZE];
            output = new Output(buffer, -1);
        }
    }

    public KryoValueEncoder(boolean useIdentityNumber) {
        super(useIdentityNumber, SerialPolicy.IDENTITY_NUMBER_KRYO4);
    }

    @Override
    protected EncoderContext createEncoderContext() {
        KryoEncoderContext context = new KryoEncoderContext();
        context.setResource(KryoCache.class, kryoCacheObjectPool.borrowObject());
        return context;
    }

    @Override
    protected void writeIdentityNumber(EncoderContext context, int identityNumber) {
        KryoCache kryoCache = context.getResource(KryoCache.class);
        Output output = kryoCache.getOutput();
        // kryo5 change writeInt to little endian, so we write int manually
        output.writeByte(identityNumber >>> 24);
        output.writeByte(identityNumber >>> 16);
        output.writeByte(identityNumber >>> 8);
        output.writeByte(identityNumber);
    }

    @Override
    protected void doEncode(Object value, EncoderContext context) {
        KryoCache kryoCache = context.getResource(KryoCache.class);
        kryoCache.getKryo().writeClassAndObject(kryoCache.getOutput(), value);
    }

    @Override
    protected byte[] getEncodedBytes(EncoderContext context) {
        KryoCache kryoCache = context.getResource(KryoCache.class);
        return kryoCache.getOutput().toBytes();
    }

    @Override
    protected void releaseResources(EncoderContext context) {
        KryoCache kryoCache = context.getResource(KryoCache.class);
        if (kryoCache != null) {
            kryoCacheObjectPool.returnObject(kryoCache);
        }
    }

    @Override
    protected String getEncoderName() {
        return "Kryo";
    }

    /** Kryo编码器上下文实现 */
    private static class KryoEncoderContext implements EncoderContext {
        private KryoCache kryoCache;

        @SuppressWarnings("unchecked")
        @Override
        public <T> T getResource(Class<T> resourceType) {
            if (resourceType == KryoCache.class) {
                return (T) kryoCache;
            }
            return null;
        }

        @Override
        public <T> void setResource(Class<T> resourceType, T resource) {
            if (resourceType == KryoCache.class) {
                this.kryoCache = (KryoCache) resource;
            }
        }
    }
}
