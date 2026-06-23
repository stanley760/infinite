package io.adana.infinite.framework.common.utils.bean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class BeanCopyConverUtilTest {

    @Test
    void testConvertTo() {
        assertThat(BeanCopyConverUtil.convertTo("source", () -> "value")).isEqualTo("value");
    }

    @Test
    void testConvertListTo() {
        assertThat(
                        BeanCopyConverUtil.convertListTo(
                                Collections.singletonList("value"), () -> "value"))
                .isEqualTo(Collections.singletonList("value"));
        assertThat(BeanCopyConverUtil.convertListTo(Collections.singletonList("value"), () -> ""))
                .isNotEqualTo(Collections.emptyList());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testConvertObj() {
        // Setup
        final ConvertCallbackFunc<String, Integer> mockCallback = mock(ConvertCallbackFunc.class);

        // Run the test
        final Integer result = BeanCopyConverUtil.convertObj("11111", () -> 11111, mockCallback);

        // Verify the results
        assertThat(result).isEqualTo(11111);
    }

    @Test
    void testCovertListObj() {

        // Run the test
        final List<String> result =
                BeanCopyConverUtil.covertListObj(
                        Collections.singletonList("value"), () -> "value", null);

        // Verify the results
        assertThat(result).isEqualTo(Collections.singletonList("value"));
    }
}
