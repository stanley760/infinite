package io.adana.infinite.framework.cache.common.core.cache.support.kryo;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import io.adana.infinite.framework.cache.common.core.cache.support.decoder.AbstractValueDecoder;
import io.adana.infinite.framework.cache.common.core.cache.support.decoder.DecoderContext;

import java.io.ByteArrayInputStream;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 15:06
 * @version: 1.0
 */
public class KryoValueDecoder extends AbstractValueDecoder {

    public static final KryoValueDecoder INSTANCE = new KryoValueDecoder(true);

    public KryoValueDecoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    protected Object doDecode(DecoderContext context) throws Exception {
        ByteArrayInputStream in = createInputStream(context.getBuffer());
        Input input = new Input(in);
        return decodeWithKryo(input);
    }


    private Object decodeWithKryo(Input input) {
        KryoValueEncoder.KryoCache kryoCache = null;
        try {
            kryoCache =  KryoValueEncoder.kryoCacheObjectPool.borrowObject();
            Kryo kryo = kryoCache.getKryo();
            ClassLoader classLoader = KryoValueDecoder.class.getClassLoader();
            Thread t = Thread.currentThread();
            ClassLoader ctxClassLoader = t.getContextClassLoader();
            if (ctxClassLoader != null) {
                classLoader = ctxClassLoader;
            }
            kryo.setClassLoader(classLoader);
            return kryo.readClassAndObject(input);
        }finally {
            if(kryoCache != null){
                KryoValueEncoder.kryoCacheObjectPool.returnObject(kryoCache);
            }
        }
    }
}
