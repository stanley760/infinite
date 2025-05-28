package io.adana.infinite.framework.cache.common.core.cache.support.decoder;

import io.adana.infinite.framework.cache.common.core.exception.CacheException;

import java.io.ByteArrayInputStream;
import java.util.Objects;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 11:37
 * @version: 1.0
 */
public abstract class AbstractValueDecoder implements ValueDecoder  {

    private final boolean useIdentityNumber;

    private final DecoderMap decoderMap = DecoderMap.defaultInstance();

    protected AbstractValueDecoder(boolean useIdentityNumber) {
        this.useIdentityNumber = useIdentityNumber;
    }

    /**
     * 创建解码上下文
     */
    protected DecoderContext createContext(byte[] buffer) {
        return new DecoderContext(buffer, useIdentityNumber, decoderMap);
    }

    /**
     * 模板方法：执行解码操作
     */
    protected abstract Object doDecode(DecoderContext context) throws Exception;

    /**
     * 兼容旧的接口方法
     */
    protected Object doApply(byte[] buffer) throws Exception {
        DecoderContext context = createContext(buffer);
        return doDecode(context);
    }

    @Override
    public Object apply(byte[] buffer) {
        try {
            if (useIdentityNumber) {
                DecoderContext context = createContext(buffer);
                int identityNumber = context.parseHeader();
                AbstractValueDecoder decoder = decoderMap.getDecoder(identityNumber);
                Objects.requireNonNull(decoder, "no decoder for identity number:" + identityNumber);
                return decoder.doApply(buffer);
            } else {
                return doApply(buffer);
            }
        } catch (Throwable e) {
            throw new CacheException("decode error", e);
        }
    }

    @Override
    public boolean useIdentityNumber() {
        return useIdentityNumber;
    }

    protected ByteArrayInputStream createInputStream(byte[] buffer) {
        if (useIdentityNumber()) {
            return new ByteArrayInputStream(buffer, 4, buffer.length - 4);
        } else {
            return new ByteArrayInputStream(buffer);
        }
    }
}
