package io.adana.infinite.framework.cache.core.support.parser;

import io.adana.infinite.framework.cache.core.constant.SerialPolicy;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.core.function.EncoderParser;
import io.adana.infinite.framework.cache.core.support.encoder.ValueEncoderFactory;
import io.adana.infinite.framework.cache.core.support.java.JavaValueDecoder;
import io.adana.infinite.framework.cache.core.support.java.JavaValueEncoder;
import io.adana.infinite.framework.cache.core.support.json.Fastjson2ValueEncoder;
import io.adana.infinite.framework.cache.core.support.kryo.KryoValueDecoder;
import io.adana.infinite.framework.cache.core.support.kryo.KryoValueEncoder;
import io.adana.infinite.framework.cache.core.support.kryo5.Kryo5ValueDecoder;
import io.adana.infinite.framework.cache.core.support.kryo5.Kryo5ValueEncoder;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * default encoder
 *
 * @author stanley
 * @version v1.0
 * @date 2025/06/14 22:52
 */
public class DefaultEncoderParser implements EncoderParser {

    protected static Map<String, String> parseQueryParameters(String query) {
        Map<String, String> m = new HashMap<>();
        if (query != null) {
            String[] pairs = query.split("&");
            for (String pair : pairs) {
                int idx = pair.indexOf("=");
                String key = idx > 0 ? pair.substring(0, idx) : pair;
                String value = idx > 0 && pair.length() > idx + 1 ? pair.substring(idx + 1) : null;
                if (value != null) {
                    m.put(key, value);
                }
            }
        }
        return m;
    }

    @Override
    public Function<Object, byte[]> parseEncoder(String valueEncoder) {
        if (valueEncoder == null) {
            throw new CacheConfigException("no serialPolicy");
        }
        valueEncoder = valueEncoder.trim();
        URI uri = URI.create(valueEncoder);
        valueEncoder = uri.getPath();
        boolean useIdentityNumber = isUseIdentityNumber(uri);
        if (SerialPolicy.KRYO.equalsIgnoreCase(valueEncoder)) {
            return ValueEncoderFactory.getInstance().getKryoEncoder(useIdentityNumber);
        } else if (SerialPolicy.JAVA.equalsIgnoreCase(valueEncoder)) {
            return ValueEncoderFactory.getInstance().getJavaEncoder(useIdentityNumber);
        } else if (SerialPolicy.KRYO5.equalsIgnoreCase(valueEncoder)) {
            return ValueEncoderFactory.getInstance().getKryo5Encoder(useIdentityNumber);
        } else if (SerialPolicy.FASTJSON2.equalsIgnoreCase(valueEncoder)) {
            return ValueEncoderFactory.getInstance().getFastjson2Encoder(useIdentityNumber);
        } else {
            throw new CacheConfigException("not supported:" + valueEncoder);
        }
    }

    @Override
    public Function<byte[], Object> parseDecoder(String valueDecoder) {
        if (valueDecoder == null) {
            throw new CacheConfigException("no serialPolicy");
        }
        valueDecoder = valueDecoder.trim();
        URI uri = URI.create(valueDecoder);
        valueDecoder = uri.getPath();
        boolean useIdentityNumber = isUseIdentityNumber(uri);
        if (SerialPolicy.KRYO.equalsIgnoreCase(valueDecoder)) {
            return new KryoValueDecoder(useIdentityNumber);
        } else if (SerialPolicy.JAVA.equalsIgnoreCase(valueDecoder)) {
            return javaValueDecoder(useIdentityNumber);
        } else if (SerialPolicy.KRYO5.equalsIgnoreCase(valueDecoder)) {
            return new Kryo5ValueDecoder(useIdentityNumber);
        } else if (SerialPolicy.FASTJSON2.equalsIgnoreCase(valueDecoder)) {
            return new Kryo5ValueDecoder(useIdentityNumber);
        } else {
            throw new CacheConfigException("not supported:" + valueDecoder);
        }
    }

    protected JavaValueDecoder javaValueDecoder(boolean useIdentityNumber) {
        return new JavaValueDecoder(useIdentityNumber);
    }

    private boolean isUseIdentityNumber(URI uri) {
        Map<String, String> params = parseQueryParameters(uri.getQuery());
        return !"false".equalsIgnoreCase(params.get("useIdentityNumber"));
    }
}
