package io.adana.infinite.framework.common.context;

import static org.junit.jupiter.api.Assertions.*;

import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GrayContextHolderTest {

    @AfterEach
    void tearDown() {
        GrayContextHolder.clear();
    }

    @Test
    void setAndGet_grayVersion() {
        GrayContextHolder.setGrayVersion("v2");
        assertEquals("v2", GrayContextHolder.getGrayVersion());
    }

    @Test
    void setAndGet_grayTag() {
        GrayContextHolder.setGrayTag("stanley");
        assertEquals("stanley", GrayContextHolder.getGrayTag());
    }

    @Test
    void clear_removesBoth() {
        GrayContextHolder.setGrayVersion("v2");
        GrayContextHolder.setGrayTag("stanley");
        GrayContextHolder.clear();
        assertNull(GrayContextHolder.getGrayVersion());
        assertNull(GrayContextHolder.getGrayTag());
    }

    @Test
    void constants_haveExpectedValues() {
        assertEquals("version", GrayConstants.HEADER_VERSION);
        assertEquals("tag", GrayConstants.HEADER_TAG);
        assertEquals("x-gray-version", GrayConstants.HEADER_GRAY_VERSION);
        assertEquals("x-gray-tag", GrayConstants.ATTACHMENT_GRAY_TAG);
        assertEquals("gray-version", GrayConstants.DUBBO_PARAM_GRAY_VERSION);
    }
}
