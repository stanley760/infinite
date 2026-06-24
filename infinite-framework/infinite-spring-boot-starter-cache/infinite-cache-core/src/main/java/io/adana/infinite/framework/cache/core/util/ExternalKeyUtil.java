package io.adana.infinite.framework.cache.core.util;

import io.adana.infinite.framework.cache.core.exception.CacheException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * @author ywb
 * @description:
 * @date 2025-05-27 11:07
 * @version 1.0
 */
public class ExternalKeyUtil {

    private static final ThreadLocal<SimpleDateFormat> DATE_FORMAT =
            ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyyMMddHHmmss,SSS"));

    private static final ObjectPool<ByteArrayOutputStream> BOS_POOL =
            new ObjectPool<>(
                    Runtime.getRuntime().availableProcessors() * 2,
                    new ObjectPool.ObjectFactory<ByteArrayOutputStream>() {
                        @Override
                        public ByteArrayOutputStream create() {
                            return new ByteArrayOutputStream();
                        }

                        @Override
                        public void reset(ByteArrayOutputStream obj) {
                            obj.reset();
                        }
                    });

    public static byte[] buildKeyAfterConvert(Object newKey, String prefix) throws IOException {
        if (newKey == null) {
            throw new NullPointerException("key can't be null");
        }

        byte[] keyBytesWithOutPrefix = convertKeyToBytes(newKey);
        return concatenateWithPrefix(keyBytesWithOutPrefix, prefix);
    }

    private static byte[] convertKeyToBytes(Object key) throws IOException {
        if (key instanceof String || key instanceof Boolean) {
            return key.toString().getBytes(StandardCharsets.UTF_8);
        }

        if (key instanceof byte[]) {
            return (byte[]) key;
        }

        if (key instanceof Number) {
            return (key.getClass().getSimpleName() + key).getBytes(StandardCharsets.UTF_8);
        }

        if (key instanceof Date) {
            return (key.getClass().getSimpleName() + DATE_FORMAT.get().format(key))
                    .getBytes(StandardCharsets.UTF_8);
        }

        if (key instanceof Serializable) {
            return serializeObject((Serializable) key);
        }

        throw new CacheException("can't convert key of class: " + key.getClass());
    }

    private static byte[] serializeObject(Serializable obj) throws IOException {
        ByteArrayOutputStream bos = BOS_POOL.borrowObject();
        try (ObjectOutputStream os = new ObjectOutputStream(bos)) {
            os.writeObject(obj);
            return bos.toByteArray();
        } finally {
            BOS_POOL.returnObject(bos);
        }
    }

    private static byte[] concatenateWithPrefix(byte[] keyBytes, String prefix) {
        byte[] prefixBytes = prefix.getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[prefixBytes.length + keyBytes.length];
        System.arraycopy(prefixBytes, 0, result, 0, prefixBytes.length);
        System.arraycopy(keyBytes, 0, result, prefixBytes.length, keyBytes.length);
        return result;
    }
}
