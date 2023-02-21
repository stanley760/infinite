package io.adana.dependencies.util;

import io.adana.infinite.common.dependencies.utils.CommonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.junit.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * @author sakura
 * @description: commonUtil
 * @datetime 2023-02-21 16:00
 * @version: 1.0
 */
@Slf4j
@SpringBootTest
public class CommonUtilTest {

    @Test
    public void getUUID() {
        String uuid = CommonUtil.getUuid();
        long numb = NumberUtils.createNumber(CommonUtil.getUuid()).longValue();
        log.info("id:{}",uuid);
        log.info("number:{}", numb);
    }
}
