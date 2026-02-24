package io.adana.infinite.framework.rpc.banner;

import com.taobao.text.util.RenderUtil;
import org.apache.commons.io.IOUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * @description generic banner
 * @author stanley
 * @date 2023/10/25 14:12:59
 * @version: v1.0
 */
public abstract class AbstractBanner {

    private final Log log = LogFactory.getLog(AbstractBanner.class);
    /**
     * Resource类
     */
    protected Class<?> resourceClass;

    /**
     * Resource位置
     */
    protected String resourceLocation;

    /**
     * 默认旗标文本
     */
    protected String defaultBanner;

    /**
     * 最终旗标文本
     */
    protected String banner;

    protected AbstractBanner(Class<?> resourceClass, String resourceLocation, String defaultBanner) {
        this.resourceClass = resourceClass;
        this.resourceLocation = resourceLocation;
        this.defaultBanner = defaultBanner;
    }

    protected void initialize() {
        String bannerText = null;
        if (resourceLocation != null) {
            try (InputStream inputStream = resourceClass.getResourceAsStream(resourceLocation)) {
                if (inputStream == null) {
                    return;
                }
                bannerText = IOUtils.toString(inputStream, StandardCharsets.UTF_8);
            } catch (Exception e) {
                log.error("read inputStream occurred errors:", e);
            } finally {
                this.banner = generateBanner(bannerText);
            }
        }

    }

    /**
     * 显示成非ansi模式
     * 
     * @author stanley
     * @date 2023/11/16 21:23:40
     * @return {@link java.lang.String}
     */
    public String getPlainBanner() {
        return RenderUtil.ansiToPlainText(banner);
    }

    public String getBanner() {
        return banner;
    }

    /**
     * generate the banner.
     * 
     * @param bannerText the text.
     * @return {@link java.lang.String}
     */
    protected abstract String generateBanner(String bannerText);
}