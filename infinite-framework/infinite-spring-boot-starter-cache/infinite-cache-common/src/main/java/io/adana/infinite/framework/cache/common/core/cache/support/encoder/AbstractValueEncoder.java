package io.adana.infinite.framework.cache.common.core.cache.support.encoder;

import io.adana.infinite.framework.cache.common.core.exception.CacheException;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 14:42
 * @version: 1.0
 */
public abstract class AbstractValueEncoder implements ValueEncoder {

    protected boolean useIdentityNumber;
    protected final int identityNumber;

    public AbstractValueEncoder(boolean useIdentityNumber, int identityNumber) {
        this.useIdentityNumber = useIdentityNumber;
        this.identityNumber = identityNumber;
    }

    @Override
    public boolean useIdentityNumber() {
        return useIdentityNumber;
    }

    @Override
    public final byte[] apply(Object value) {
        // 1. 获取输出流或缓冲区
        EncoderContext context = createEncoderContext();
        try {
            // 2. 写入身份标识（如果需要）
            if (useIdentityNumber) {
                writeIdentityNumber(context, identityNumber);
            }
            // 3. 执行具体的编码逻辑
            doEncode(value, context);
            // 4. 获取编码结果
            return getEncodedBytes(context);
        } catch (Exception e) {
            throw wrapEncodingException(e);
        } finally {
            // 5. 清理资源
            releaseResources(context);
        }
    }

    /**
     * 创建编码上下文
     */
    protected abstract EncoderContext createEncoderContext();

    /**
     * 写入身份标识号
     */
    protected abstract void writeIdentityNumber(EncoderContext context, int identityNumber);

    /**
     * 执行具体的编码逻辑
     */
    protected abstract void doEncode(Object value, EncoderContext context) throws Exception;

    /**
     * 获取编码后的字节数组
     */
    protected abstract byte[] getEncodedBytes(EncoderContext context);

    /**
     * 释放资源
     */
    protected abstract void releaseResources(EncoderContext context);

    /**
     * 包装编码异常
     */
    protected CacheException wrapEncodingException(Exception e) {
        return new CacheException(getEncoderName() + " Encode error. " + "msg=" + e.getMessage(), e);
    }

    /**
     * 获取编码器名称，用于异常信息
     */
    protected abstract String getEncoderName();
}
