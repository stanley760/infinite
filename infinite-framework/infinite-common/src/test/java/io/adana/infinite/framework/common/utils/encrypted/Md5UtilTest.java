package io.adana.infinite.framework.common.utils.encrypted;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class Md5UtilTest {

    @Test
    void testEncodeByMd5() {
        assertThat(Md5Util.encodeBase64ByMd5("str")).isEqualTo("NBvpfZr/kMmXg0f2b5Rbdw==");
    }
}
