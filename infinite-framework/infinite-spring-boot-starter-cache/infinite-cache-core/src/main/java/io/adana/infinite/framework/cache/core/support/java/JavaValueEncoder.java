package io.adana.infinite.framework.cache.core.support.java;

import io.adana.infinite.framework.cache.core.constant.SerialPolicy;
import io.adana.infinite.framework.cache.core.support.encoder.AbstractValueEncoder;
import io.adana.infinite.framework.cache.core.support.encoder.EncoderContext;
import io.adana.infinite.framework.cache.core.util.ObjectPool;
import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;

/**
 * @author stanley
 * @description: java encoder
 * @date 2025-05-27 10:23
 * @version 1.0
 */
public class JavaValueEncoder extends AbstractValueEncoder {

    public static final JavaValueEncoder INSTANCE = new JavaValueEncoder(true);
    private static final int INIT_BUF_SIZE = 2048;

    // 对象池统一管理
    private static final ObjectPool<ByteArrayOutputStream> BOS_POOL =
            new ObjectPool<>(
                    16,
                    new ObjectPool.ObjectFactory<ByteArrayOutputStream>() {
                        @Override
                        public ByteArrayOutputStream create() {
                            return new ByteArrayOutputStream(INIT_BUF_SIZE);
                        }

                        @Override
                        public void reset(ByteArrayOutputStream obj) {
                            obj.reset();
                        }
                    });

    public JavaValueEncoder(boolean useIdentityNumber) {
        super(useIdentityNumber, SerialPolicy.IDENTITY_NUMBER_JAVA);
    }

    @Override
    protected EncoderContext createEncoderContext() {
        JavaEncoderContext context = new JavaEncoderContext();
        context.setResource(ByteArrayOutputStream.class, BOS_POOL.borrowObject());
        return context;
    }

    @Override
    protected void writeIdentityNumber(EncoderContext context, int identityNumber) {
        ByteArrayOutputStream bos = context.getResource(ByteArrayOutputStream.class);
        bos.write((identityNumber >> 24) & 0xFF);
        bos.write((identityNumber >> 16) & 0xFF);
        bos.write((identityNumber >> 8) & 0xFF);
        bos.write(identityNumber & 0xFF);
    }

    @Override
    protected void doEncode(Object value, EncoderContext context) throws Exception {
        ByteArrayOutputStream bos = context.getResource(ByteArrayOutputStream.class);
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(value);
        oos.flush();
    }

    @Override
    protected byte[] getEncodedBytes(EncoderContext context) {
        ByteArrayOutputStream bos = context.getResource(ByteArrayOutputStream.class);
        return bos.toByteArray();
    }

    @Override
    protected void releaseResources(EncoderContext context) {
        ByteArrayOutputStream bos = context.getResource(ByteArrayOutputStream.class);
        if (bos != null) {
            BOS_POOL.returnObject(bos);
        }
    }

    @Override
    protected String getEncoderName() {
        return "Java";
    }

    /** Java编码器上下文实现 */
    private static class JavaEncoderContext implements EncoderContext {
        private ByteArrayOutputStream bos;

        @SuppressWarnings("unchecked")
        @Override
        public <T> T getResource(Class<T> resourceType) {
            if (resourceType == ByteArrayOutputStream.class) {
                return (T) bos;
            }
            return null;
        }

        @Override
        public <T> void setResource(Class<T> resourceType, T resource) {
            if (resourceType == ByteArrayOutputStream.class) {
                this.bos = (ByteArrayOutputStream) resource;
            }
        }
    }
}
