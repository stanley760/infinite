package io.adana.infinite.framework.rpc.event.dubbo;

import com.taobao.text.Color;
import io.adana.infinite.framework.rpc.banner.Description;
import io.adana.infinite.framework.rpc.banner.DescriptionBanner;
import io.adana.infinite.framework.rpc.banner.LogoBanner;
import io.adana.infinite.framework.rpc.domain.DubboConstant;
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
 */
@Order(Integer.MIN_VALUE)
public class DubboBannerApplicationListener
        implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    private DubboBannerApplicationListener() {}

    private static final Log log = LogFactory.getLog(DubboBannerApplicationListener.class);

    private static Banner.Mode bannerMode = Banner.Mode.CONSOLE;

    public static void setBannerMode(Banner.Mode bannerMode) {
        DubboBannerApplicationListener.bannerMode = bannerMode;
    }

    /**
     * @author sakura
     * @date 2023/10/16 17:40:12
     * @param event published event
     */
    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        if (bannerMode == Banner.Mode.OFF) {
            log.info("Disable printing of the banner");
            return;
        }
        String bannerText = this.buildBannerText();
        if (bannerMode == Banner.Mode.CONSOLE) {
            System.out.println(bannerText);
        } else if (bannerMode == Banner.Mode.LOG) {
            log.info(bannerText);
        }
    }

    private String buildBannerText() {
        String version = DubboConstant.VERSION != null ? DubboConstant.VERSION : "unknown";

        // 创建 LogoBanner - 使用 banner.txt 资源文件
        // 6个元素，每个元素1行，使用青色、红色、红色、黄色、黄色、洋红色
        LogoBanner logoBanner =
                new LogoBanner(
                        DubboBannerApplicationListener.class,
                        "/banner.txt",
                        "",
                        6,
                        1,
                        new Color[] {
                            Color.cyan,
                            Color.red,
                            Color.red,
                            Color.yellow,
                            Color.yellow,
                            Color.magenta
                        },
                        false);

        // 创建 Description - Dubbo 版本信息
        Description versionDescription = new Description("Dubbo Version:", version, 0, 1);
        Description siteDescription = new Description("Site:", DubboConstant.WEB_SITE, 0, 1);

        // 构建 banner 文本

        DescriptionBanner descriptionBanner = new DescriptionBanner();

        return logoBanner.getBanner()
                + System.lineSeparator()
                + descriptionBanner.getBanner(
                        java.util.Arrays.asList(versionDescription, siteDescription));
    }
}
