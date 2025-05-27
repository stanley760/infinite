package io.adana.infinite.framework.cache.common.core.cache.support.kryo5;

import com.esotericsoftware.kryo.kryo5.Kryo;
import com.esotericsoftware.kryo.kryo5.io.Output;
import com.esotericsoftware.kryo.kryo5.serializers.CompatibleFieldSerializer;
import io.adana.infinite.framework.cache.common.core.cache.support.ObjectPool;
import io.adana.infinite.framework.cache.common.core.cache.support.encoder.AbstractValueEncoder;
import io.adana.infinite.framework.cache.common.core.cache.support.encoder.EncoderContext;
import io.adana.infinite.framework.cache.common.core.constant.SerialPolicy;
import lombok.Getter;

/**
 * @author ywb
 * @description: encoder by the way of kryo5
 * @datetime 2025-05-27 14:40
 * @version: 1.0
 */
public class Kryo5ValueEncoder extends AbstractValueEncoder {
    public static final Kryo5ValueEncoder INSTANCE = new Kryo5ValueEncoder(true);

    private static final int INIT_BUFFER_SIZE = 2048;

    //Default size = 32K
    static ObjectPool<Kryo5Cache> kryoCacheObjectPool = new ObjectPool<>(16, new ObjectPool.ObjectFactory<>() {
        @Override
        public Kryo5Cache create() {
            return new Kryo5Cache();
        }

        @Override
        public void reset(Kryo5Cache obj) {
            obj.getKryo().reset();
            obj.getOutput().reset();
        }
    });

    @Getter
    public static class Kryo5Cache {
        final Output output;
        final Kryo kryo;
        public Kryo5Cache(){
            kryo = new Kryo();
            kryo.setDefaultSerializer(CompatibleFieldSerializer.class);
            kryo.setRegistrationRequired(false);
            output = new Output(INIT_BUFFER_SIZE, -1);
        }

    }

    public Kryo5ValueEncoder(boolean useIdentityNumber) {
        super(useIdentityNumber, SerialPolicy.IDENTITY_NUMBER_KRYO5);
    }

    @Override
    protected EncoderContext createEncoderContext() {
        Kryo5ValueEncoder.Kryo5EncoderContext context = new Kryo5ValueEncoder.Kryo5EncoderContext();
        context.setResource(Kryo5ValueEncoder.Kryo5Cache.class, kryoCacheObjectPool.borrowObject());
        return context;
    }

    @Override
    protected void writeIdentityNumber(EncoderContext context, int identityNumber) {
        Kryo5ValueEncoder.Kryo5Cache kryo5Cache = context.getResource(Kryo5ValueEncoder.Kryo5Cache.class);
        Output output = kryo5Cache.getOutput();
        // kryo5 change writeInt to little endian, so we write int manually
        output.writeByte(identityNumber >>> 24);
        output.writeByte(identityNumber >>> 16);
        output.writeByte(identityNumber >>> 8);
        output.writeByte(identityNumber);
    }

    @Override
    protected void doEncode(Object value, EncoderContext context) {
        Kryo5ValueEncoder.Kryo5Cache kryo5Cache = context.getResource(Kryo5ValueEncoder.Kryo5Cache.class);
        kryo5Cache.getKryo().writeClassAndObject(kryo5Cache.getOutput(), value);
    }

    @Override
    protected byte[] getEncodedBytes(EncoderContext context) {
        Kryo5ValueEncoder.Kryo5Cache kryo5Cache = context.getResource(Kryo5ValueEncoder.Kryo5Cache.class);
        return kryo5Cache.getOutput().toBytes();
    }

    @Override
    protected void releaseResources(EncoderContext context) {
        Kryo5ValueEncoder.Kryo5Cache kryoCache = context.getResource(Kryo5ValueEncoder.Kryo5Cache.class);
        if (kryoCache != null) {
            kryoCacheObjectPool.returnObject(kryoCache);
        }
    }

    @Override
    protected String getEncoderName() {
        return "Kryo5";
    }

    /**
     * Kryo编码器上下文实现
     */
    private static class Kryo5EncoderContext implements EncoderContext {
        private Kryo5ValueEncoder.Kryo5Cache kryoCache;

        @SuppressWarnings("unchecked")
        @Override
        public <T> T getResource(Class<T> resourceType) {
            if (resourceType == Kryo5ValueEncoder.Kryo5Cache.class) {
                return (T) kryoCache;
            }
            return null;
        }

        @Override
        public <T> void setResource(Class<T> resourceType, T resource) {
            if (resourceType == Kryo5ValueEncoder.Kryo5Cache.class) {
                this.kryoCache = (Kryo5ValueEncoder.Kryo5Cache) resource;
            }
        }
    }
}
