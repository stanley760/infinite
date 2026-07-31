package io.adana.infinite.framework.cache.lettuce.codec;

import io.lettuce.core.codec.RedisCodec;
import java.nio.ByteBuffer;

/**
 * Created on 2017/4/28.
 *
 * @author ss
 */
@SuppressWarnings("unchecked")
public class LettuceRedisCacheCodec<K, V> implements RedisCodec<K, V> {

    @Override
    public ByteBuffer encodeKey(Object key) {
        byte[] bytes = (byte[]) key;
        return ByteBuffer.wrap(bytes);
    }

    @Override
    public K decodeKey(ByteBuffer bytes) {
        return (K) convert(bytes);
    }

    @Override
    public ByteBuffer encodeValue(Object value) {
        byte[] bytes = (byte[]) value;
        return ByteBuffer.wrap(bytes);
    }

    @Override
    public V decodeValue(ByteBuffer bytes) {
        return (V) convert(bytes);
    }

    private Object convert(ByteBuffer bytes) {
        byte[] bs = new byte[bytes.remaining()];
        bytes.get(bs);
        return bs;
    }
}
