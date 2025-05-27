package io.adana.infinite.framework.cache.common.core.cache.support.json;

import io.adana.infinite.framework.cache.common.core.cache.support.encoder.AbstractValueEncoder;
import io.adana.infinite.framework.cache.common.core.cache.support.encoder.EncoderContext;
import io.adana.infinite.framework.cache.common.core.constant.SerialPolicy;
import io.adana.infinite.framework.cache.common.core.domain.response.CacheValueHolder;
import lombok.Getter;
import lombok.Setter;

import java.nio.charset.StandardCharsets;

/**
 * @author stanley
 * @description: TODO
 * @datetime 2025-05-27 16:43
 * @version: 1.0
 */
public abstract class AbstractJsonValueEncoder extends AbstractValueEncoder {

    public AbstractJsonValueEncoder(boolean useIdentityNumber) {
        super(useIdentityNumber, SerialPolicy.IDENTITY_NUMBER_FASTJSON2);
    }

    /**
     * 编码单个值为JSON字节数组
     */
    protected abstract byte[] encodeSingleValue(Object value);

    @Override
    protected EncoderContext createEncoderContext() {
        return new JsonEncoderContext();
    }

    @Override
    protected void writeIdentityNumber(EncoderContext context, int identityNumber) {
        JsonEncoderContext jsonContext = (JsonEncoderContext) context;
        byte[] buffer = jsonContext.getBuffer();
        int index = jsonContext.getIndex();
        calculateBuffer(buffer, index, identityNumber);
        jsonContext.setIndex(index + 4);
    }

    @Override
    protected void doEncode(Object value, EncoderContext context) {
        JsonEncoderContext jsonContext = (JsonEncoderContext) context;
        JsonData[] data = encode(value);
        int len = len(data);
        byte[] buffer = useIdentityNumber ? new byte[len + 4] : new byte[len];
        jsonContext.setBuffer(buffer);
        jsonContext.setIndex(useIdentityNumber ? 4 : 0);

        if (data == null) {
            writeShort(buffer, jsonContext.getIndex(), -1);
        } else {
            int index = writeShort(buffer, jsonContext.getIndex(), data.length);
            jsonContext.setIndex(index);
            for (JsonData d : data) {
                if (d == null) {
                    index = writeShort(buffer, index, -1);
                } else {
                    index = writeShort(buffer, index, d.getClassName().length);
                    index = writeBytes(buffer, index, d.getClassName());
                    index = writeInt(buffer, index, d.getData().length);
                    index = writeBytes(buffer, index, d.getData());
                }
            }
            jsonContext.setIndex(index);
        }
    }

    @Override
    protected byte[] getEncodedBytes(EncoderContext context) {
        JsonEncoderContext jsonContext = (JsonEncoderContext) context;
        return jsonContext.getBuffer();
    }

    @Override
    protected void releaseResources(EncoderContext context) {
        // do nothing
    }

    @Override
    protected String getEncoderName() {
        return "Fastjson";
    }

    private int len(JsonData[] data) {
        if (data == null) {
            return 2;
        }
        int x = 2;
        for (JsonData d : data) {
            if (d == null) {
                x += 2;
            } else {
                x += 2 + d.getClassName().length + 4 + d.getData().length;
            }
        }
        return x;
    }

    private int writeInt(byte[] buf, int index, int value) {
        calculateBuffer(buf, index, value);
        return index + 4;
    }

    private void calculateBuffer(byte[] buf, int index, int value) {
        buf[index] = (byte) (value >> 24 & 0xFF);
        buf[index + 1] = (byte) (value >> 16 & 0xFF);
        buf[index + 2] = (byte) (value >> 8 & 0xFF);
        buf[index + 3] = (byte) (value & 0xFF);
    }

    private int writeShort(byte[] buf, int index, int value) {
        buf[index] = (byte) (value >> 8 & 0xFF);
        buf[index + 1] = (byte) (value & 0xFF);
        return index + 2;
    }

    private int writeBytes(byte[] buf, int index, byte[] data) {
        System.arraycopy(data, 0, buf, index, data.length);
        return index + data.length;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private JsonData[] encode(Object value) {
        switch (value) {
            case null -> {
                return null;
            }
            case CacheValueHolder h -> {
                Object bizObject = h.getValue();
                h.setValue(null);
                JsonData[] result = new JsonData[2];
                result[0] = encodeJsonData(h);
                result[1] = encodeJsonData(bizObject);
                h.setValue(bizObject);
                return result;
            }
            // TODO add more types if needed
//            case CacheMessage cm -> {
//                Object[] keys = cm.getKeys();
//                cm.setKeys(null);
//                JsonData[] result = keys == null ? new JsonData[1] : new JsonData[keys.length + 1];
//                result[0] = encodeJsonData(cm);
//                if (keys != null) {
//                    for (int i = 0; i < keys.length; i++) {
//                        result[i + 1] = encodeJsonData(keys[i]);
//                    }
//                }
//                cm.setKeys(keys);
//                return result;
//            }
            default -> {
                return new JsonData[]{encodeJsonData(value)};
            }
        }
    }

    private JsonData encodeJsonData(Object value) {
        if (value == null) {
            return null;
        }
        JsonData jsonData = new JsonData();
        jsonData.setClassName(value.getClass().getName().getBytes(StandardCharsets.UTF_8));
        jsonData.setData(encodeSingleValue(value));
        return jsonData;
    }

    /**
     * JSON编码器上下文实现
     */
    private static class JsonEncoderContext implements EncoderContext {
        private byte[] buffer;
        private int index;

        public byte[] getBuffer() {
            return buffer;
        }

        public void setBuffer(byte[] buffer) {
            this.buffer = buffer;
        }

        public int getIndex() {
            return index;
        }

        public void setIndex(int index) {
            this.index = index;
        }

        @Override
        public <T> T getResource(Class<T> resourceType) {
            if (resourceType == byte[].class) {
                return (T) buffer;
            }
            return null;
        }

        @Override
        public <T> void setResource(Class<T> resourceType, T resource) {
            if (resourceType == byte[].class) {
                this.buffer = (byte[]) resource;
            }
        }
    }

    @Setter
    @Getter
    private static class JsonData {
        private byte[] className;
        private byte[] data;

    }
}
