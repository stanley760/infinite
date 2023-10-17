package io.adana.common.dubbo.event;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.boot.Banner;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.annotation.Order;

/**
 * @description dubbo banner's event
 * @author sakura
 * @date 2023/10/16 17:38
 * @version v1.0
 **/
@Order(Integer.MIN_VALUE)
public class DubboBannerApplicationListener implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    private DubboBannerApplicationListener() {}

    private static final Log log = LogFactory.getLog(DubboBannerApplicationListener.class);

    private static Banner.Mode BANNER_MODE = Banner.Mode.CONSOLE;

    public static void setBannerMode(Banner.Mode bannerMode) {
        BANNER_MODE = bannerMode;
    }

    /**
     *
     * @author sakura
     * @date 2023/10/16 17:40:12
     * @param event published event
     */
    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        if (BANNER_MODE == Banner.Mode.OFF) {
            log.info("Disable printing of the banner");
            return;
        }
        String bannerText = this.buildBannerText();
        if (BANNER_MODE == Banner.Mode.CONSOLE) {
            log.info("Print the banner to System.out.");
        } else if (BANNER_MODE == Banner.Mode.LOG) {
            log.info("Print the banner to the log file.");
        }
    }

    private String buildBannerText() {
        StringBuilder bannerTextBuilder = new StringBuilder();
        // todo
//        bannerTextBuilder.append(DubboConstant.LINE_SEPARATOR).append(DubboLogo.dubbo)
//                .append(" :: Dubbo ::        (v").append(Version.getVersion()).append(")")
//                .append(DubboSpringBootStarterConstants.LINE_SEPARATOR);
        return bannerTextBuilder.toString();
    }
}
