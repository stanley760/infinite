package io.adana.infinite.framework.web.context;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

/**
 * @author ywb
 * @description:
 * @datetime 2025-02-28 17:16
 * @version: 1.0
 */
@Slf4j
@Component
public class FileUploadInitializingBean implements InitializingBean {
    @Override
    public void afterPropertiesSet() throws Exception {
        log.info("init FileUploadStrategy ......");
        FileUploadContext.INSTANCE.init();
    }
}
