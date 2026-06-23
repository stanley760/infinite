package io.adana.infinite.framework.common.utils.encrypted;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DesUtilTest {

    @Test
    void testEncodeByBase64() {
        assertThat(DesUtil.encodeByBase64("content".getBytes())).isEqualTo("Y29udGVudA==");
    }

    @Test
    void testDecodeByBase64() {
        byte[] arr = {114, -119, -19, 122, 123};
        assertThat(DesUtil.decodeByBase64("content")).isEqualTo(arr);
    }

    //    @Test
    //    void testEncrypt() {
    //        assertThat(DesUtil.encrypt("target", "AES",
    // "key")).isEqualTo("aeh8Pt5CbLWHTJz0kCl/ew==");
    //    }
    //
    //    @Test
    //    void testDecrypt() {
    //        assertThat(DesUtil.decrypt("aeh8Pt5CbLWHTJz0kCl/ew==", "AES",
    // "key")).isEqualTo("target");
    //    }
}
