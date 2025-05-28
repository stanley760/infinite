package io.adana.infinite.framework.cache.common.core.cache.support.json;

import io.adana.infinite.framework.cache.common.core.cache.support.CacheMessage;
import io.adana.infinite.framework.cache.common.core.cache.support.decoder.AbstractValueDecoder;
import io.adana.infinite.framework.cache.common.core.cache.support.decoder.DecoderContext;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheValueHolder;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-27 17:40
 * @version: 1.0
 */
public abstract class AbstractJsonValueDecoder extends AbstractValueDecoder {

    public AbstractJsonValueDecoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected Object doDecode(DecoderContext context) throws Exception {
        short objCount = context.readShort(context.getCurrentIndex());
        context.moveIndex(2);

        if (objCount < 0) {
            return null;
        }

        Object obj = readObject(context);
        switch (obj) {
            case null -> {
                return null;
            }
            case CacheValueHolder h -> {
                h.setValue(readObject(context));
                return h;
            }
            case CacheMessage cm -> {
                if (objCount > 1) {
                    Object[] keys = new Object[objCount - 1];
                    for (int i = 0; i < objCount - 1; i++) {
                        keys[i] = readObject(context);
                    }
                    cm.setKeys(keys);
                }
                return cm;
            }
            default -> {
                return obj;
            }
        }

    }

    private Object readObject(DecoderContext context) throws Exception {
        int index = context.getCurrentIndex();
        short classNameLen = context.readShort(index);
        index += 2;

        if (classNameLen < 0) {
            context.setCurrentIndex(index);
            return null;
        } else {
            String className = context.readString(index, classNameLen);
            index += classNameLen;
            Class<?> clazz = Class.forName(className);
            int size = context.readInt(index);
            index += 4;
            Object obj = parseObject(context.getBuffer(), index, size, clazz);
            index += size;
            context.setCurrentIndex(index);
            return obj;
        }
    }

    protected abstract Object parseObject(byte[] buffer, int index, int len, Class<?> clazz);
}
