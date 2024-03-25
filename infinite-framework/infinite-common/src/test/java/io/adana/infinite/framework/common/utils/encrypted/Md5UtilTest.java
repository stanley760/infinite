package io.adana.infinite.framework.common.utils.encrypted;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class Md5UtilTest {

    @Test
    void testEncodeByMd5() {
        assertThat(Md5Util.encodeByMd5("str")).isEqualTo("NBvpfZr/kMmXg0f2b5Rbdw==");
    }
}
