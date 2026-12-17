package io.adana.infinite.framework.cache.core.support.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.adana.infinite.framework.cache.core.support.json.Fastjson2ValueDecoder;
import io.adana.infinite.framework.cache.core.support.json.Fastjson2ValueEncoder;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * FASTJSON2 编解码回归测试。
 *
 * <p>历史 bug：1) parseDecoder 将 FASTJSON2 误映射为 Kryo5ValueDecoder；2) DecoderMap 未注册 FASTJSON2 身份号；3)
 * JSON 编码器在缓冲区分配前写身份标识导致 NPE。三者叠加使 FASTJSON2 远程缓存读写全部不可用。
 */
class DefaultEncoderParserTest {

    private final DefaultEncoderParser parser = new DefaultEncoderParser();

    @Test
    void fastjson2Decoder_isFastjson2Decoder() {
        assertInstanceOf(Fastjson2ValueDecoder.class, parser.parseDecoder("FASTJSON2"));
        assertInstanceOf(
                Fastjson2ValueDecoder.class,
                parser.parseDecoder("FASTJSON2?useIdentityNumber=false"));
    }

    @Test
    void fastjson2Encoder_isFastjson2Encoder() {
        assertInstanceOf(Fastjson2ValueEncoder.class, parser.parseEncoder("FASTJSON2"));
    }

    @Test
    void roundTrip_withIdentityNumber() {
        Function<Object, byte[]> encoder = parser.parseEncoder("FASTJSON2");
        Function<byte[], Object> decoder = parser.parseDecoder("FASTJSON2");

        Pojo value = new Pojo("名称", 42);
        Object decoded = decoder.apply(encoder.apply(value));

        Pojo result = assertInstanceOf(Pojo.class, decoded);
        assertEquals("名称", result.name);
        assertEquals(42, result.count);
    }

    @Test
    void roundTrip_withoutIdentityNumber() {
        Function<Object, byte[]> encoder = parser.parseEncoder("FASTJSON2?useIdentityNumber=false");
        Function<byte[], Object> decoder = parser.parseDecoder("FASTJSON2?useIdentityNumber=false");

        Pojo value = new Pojo("名称", 42);
        Object decoded = decoder.apply(encoder.apply(value));

        Pojo result = assertInstanceOf(Pojo.class, decoded);
        assertEquals("名称", result.name);
        assertEquals(42, result.count);
    }

    /** 私有字段无 setter 的 POJO（模拟领域聚合），验证 fastjson2 默认字段注入 */
    public static class Pojo {
        private String name;
        private int count;

        public Pojo() {}

        public Pojo(String name, int count) {
            this.name = name;
            this.count = count;
        }

        public String getName() {
            return name;
        }

        public int getCount() {
            return count;
        }
    }
}
