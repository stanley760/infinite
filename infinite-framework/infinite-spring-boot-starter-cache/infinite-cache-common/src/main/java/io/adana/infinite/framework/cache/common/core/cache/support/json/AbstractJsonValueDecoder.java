package io.adana.infinite.framework.cache.common.core.cache.support.json;

import io.adana.infinite.framework.cache.common.core.cache.support.decoder.AbstractValueDecoder;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheValueHolder;

import java.nio.charset.StandardCharsets;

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
    public Object apply(byte[] buffer) {
        int[] indexHolder = new int[1];
        indexHolder[0] = useIdentityNumber() ? 4 : 0;
        short objCount = readShort(buffer, indexHolder[0]);
        indexHolder[0] = indexHolder[0] + 2;
        if (objCount < 0) {
            return null;
        }
        Object obj = readObject(buffer, indexHolder);
        switch (obj) {
            case null -> {
                return null;
            }
            case CacheValueHolder h -> {
                h.setValue(readObject(buffer, indexHolder));
                return h;
            }
            // TODO
//            case CacheMessage cm -> {
//                if (objCount > 1) {
//                    Object[] keys = new Object[objCount - 1];
//                    for (int i = 0; i < objCount - 1; i++) {
//                        keys[i] = readObject(buffer, indexHolder);
//                    }
//                    cm.setKeys(keys);
//                }
//                return cm;
//            }
            default -> {
                return obj;
            }
        }
    }

    private int readInt(byte[] buf, int index) {
        int x = buf[index] & 0xFF;
        x = (x << 8) | (buf[index + 1] & 0xFF);
        x = (x << 8) | (buf[index + 2] & 0xFF);
        x = (x << 8) | (buf[index + 3] & 0xFF);
        return x;
    }

    private short readShort(byte[] buf, int index) {
        int x = buf[index] & 0xFF;
        x = (x << 8) | (buf[index + 1] & 0xFF);
        return (short) x;
    }

    private Object readObject(byte[] buf, int[] indexHolder)  {
        int index = indexHolder[0];
        short classNameLen = readShort(buf, index);
        index += 2;
        if (classNameLen < 0) {
            indexHolder[0] = index;
            return null;
        } else {
            String className = new String(buf, index, classNameLen, StandardCharsets.UTF_8);
            index += classNameLen;
            Class<?> clazz = null;
            try {
                clazz = Class.forName(className);
            } catch (ClassNotFoundException e) {
                throw new RuntimeException(e);
            }
            int size = readInt(buf, index);
            index += 4;
            Object obj = parseObject(buf, index, size, clazz);
            index += size;
            indexHolder[0] = index;
            return obj;
        }
    }

    protected abstract Object parseObject(byte[] buffer, int index, int len, Class<?> clazz);
}
