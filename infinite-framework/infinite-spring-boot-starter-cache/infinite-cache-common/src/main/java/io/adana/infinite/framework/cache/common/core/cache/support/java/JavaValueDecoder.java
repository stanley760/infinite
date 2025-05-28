package io.adana.infinite.framework.cache.common.core.cache.support.java;

import io.adana.infinite.framework.cache.common.core.cache.support.decoder.AbstractValueDecoder;
import io.adana.infinite.framework.cache.common.core.cache.support.decoder.DecoderContext;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;

/**
 * @author stanley
 * @description: decode context with java serialization
 * @datetime 2025-05-27 14:10
 * @version: 1.0
 */
public class JavaValueDecoder extends AbstractValueDecoder {

    public static final JavaValueDecoder INSTANCE = new JavaValueDecoder(true);

    public JavaValueDecoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    protected Object doDecode(DecoderContext context) throws Exception {
        ByteArrayInputStream in = createInputStream(context.getBuffer());
        ObjectInputStream ois = createObjectInputStream(in);
        return ois.readObject();
    }

    protected ObjectInputStream createObjectInputStream(ByteArrayInputStream in) throws IOException {
        return new ObjectInputStream(in);
    }
}
