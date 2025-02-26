package io.adana.infinite.framework.common.utils;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.junit.jupiter.api.Test;
import org.springframework.format.annotation.NumberFormat;

/**
 * @author sakura
 * @description: commonUtil
 * @datetime 2023-02-21 16:00
 * @version: 1.0
 */
@Slf4j
class CommonUtilTest {

    @Test
    void testUUID() {
        String uuid = CommonUtil.getUuid();
        long numb = NumberUtils.toLong(CommonUtil.getUuid());
        log.info("id:{}", uuid);
        log.info("number:{}", numb);
    }
}
