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
    private final DecoderMap decoderMap;

    protected AbstractValueDecoder(boolean useIdentityNumber) {
        this.useIdentityNumber = useIdentityNumber;
        this.decoderMap = DecoderMap.defaultInstance();
    }

    protected AbstractValueDecoder(boolean useIdentityNumber, DecoderMap decoderMap) {
        this.useIdentityNumber = useIdentityNumber;
        this.decoderMap = decoderMap;
    }

    @Override
    public boolean useIdentityNumber() {
        return useIdentityNumber;
    }

    protected int parseHeader(byte[] buf) {
        int x = 0;
        x = x | (buf[0] & 0xFF);
        x <<= 8;
        x = x | (buf[1] & 0xFF);
        x <<= 8;
        x = x | (buf[2] & 0xFF);
        x <<= 8;
        x = x | (buf[3] & 0xFF);
        return x;
    }

    protected abstract Object doDecode(byte[] buffer) throws Exception;

    protected ByteArrayInputStream createInputStream(byte[] buffer) {
        if (useIdentityNumber()) {
            return new ByteArrayInputStream(buffer, 4, buffer.length - 4);
        } else {
            return new ByteArrayInputStream(buffer);
        }
    }
    @Override
    public Object apply(byte[] buffer) {
        try {
            if (useIdentityNumber) {
                int identityNumber = parseHeader(buffer);
                AbstractValueDecoder decoder = decoderMap.getDecoder(identityNumber);
                Objects.requireNonNull(decoder, "no decoder for identity number:" + identityNumber);
                return decoder.apply(buffer);
            } else {
                return doDecode(buffer);
            }
        } catch (Exception e) {
            throw new CacheException("decode error", e);
        }
    }
}
