package io.adana.infinite.framework.cache.common.core.cache.support.kryo5;

import com.esotericsoftware.kryo.kryo5.Kryo;
import com.esotericsoftware.kryo.kryo5.io.Input;
import io.adana.infinite.framework.cache.common.core.cache.support.decoder.AbstractValueDecoder;
import io.adana.infinite.framework.cache.common.core.cache.support.decoder.DecoderContext;

import java.io.ByteArrayInputStream;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 14:35
 * @version: 1.0
 */
public class Kryo5ValueDecoder extends AbstractValueDecoder {
    public static final Kryo5ValueDecoder INSTANCE = new Kryo5ValueDecoder(true);

    public Kryo5ValueDecoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    protected Object doDecode(DecoderContext context) throws Exception {
        ByteArrayInputStream in = createInputStream(context.getBuffer());
        Input input = new Input(in);
        return decodeWithKryo5(input);
    }

    private Object decodeWithKryo5(Input input) {
        Kryo5ValueEncoder.Kryo5Cache kryoCache = null;
        try {
            kryoCache = Kryo5ValueEncoder.kryoCacheObjectPool.borrowObject();
            Kryo kryo = kryoCache.getKryo();
            configureKryoClassLoader(kryo);
            return kryo.readClassAndObject(input);
        } finally {
            if (kryoCache != null) {
                Kryo5ValueEncoder.kryoCacheObjectPool.returnObject(kryoCache);
            }
        }
    }

    private void configureKryoClassLoader(Kryo kryo) {
        ClassLoader classLoader = Kryo5ValueDecoder.class.getClassLoader();
        Thread t = Thread.currentThread();
        ClassLoader ctxClassLoader = t.getContextClassLoader();
        if (ctxClassLoader != null) {
            classLoader = ctxClassLoader;
        }
        kryo.setClassLoader(classLoader);
    }
}
