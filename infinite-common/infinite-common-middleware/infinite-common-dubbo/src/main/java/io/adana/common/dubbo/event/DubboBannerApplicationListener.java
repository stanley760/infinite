package io.adana.common.dubbo.event;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.boot.Banner;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * @description dubbo banner's event
 * @author sakura
 * @date 2023/10/16 17:38
 * @version v1.0
 **/
@Order(Integer.MIN_VALUE)
@Component
public class DubboBannerApplicationListener implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    private DubboBannerApplicationListener() {}

    private static final Log logger = LogFactory.getLog(DubboBannerApplicationListener.class);

    private static Banner.Mode BANNER_MODE;

    static {
        BANNER_MODE = Banner.Mode.CONSOLE;
    }

    /**
     *
     * @author sakura
     * @date 2023/10/16 17:40:12
     * @param event published event
     */
    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {

    }

    private String buildBannerText() {
        StringBuilder bannerTextBuilder = new StringBuilder();
        return bannerTextBuilder.toString();
    }
}
