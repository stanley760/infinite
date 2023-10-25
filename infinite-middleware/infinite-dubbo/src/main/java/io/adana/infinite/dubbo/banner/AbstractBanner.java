package io.adana.infinite.dubbo.banner;

import com.taobao.text.util.RenderUtil;
import org.apache.commons.io.IOUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * @Description: generic banner
 * @author: stanley
 * @Date: 2023/10/25 14:12:59
 * @version: v1.0
 */
public abstract class AbstractBanner {

    private final Log log = LogFactory.getLog(AbstractBanner.class);
    // Resource类
    protected Class<?> resourceClass;

    // Resource位置
    protected String resourceLocation;

    // 默认旗标文本
    protected String defaultBanner;

    // 最终旗标文本
    protected String banner;

    public AbstractBanner(Class<?> resourceClass, String resourceLocation, String defaultBanner) {
        this.resourceClass = resourceClass;
        this.resourceLocation = resourceLocation;
        this.defaultBanner = defaultBanner;
    }

    protected void initialize() {
        String bannerText = null;
        if (resourceLocation != null) {
            try(InputStream inputStream = resourceClass.getResourceAsStream(resourceLocation)) {
                bannerText = IOUtils.toString(inputStream, StandardCharsets.UTF_8);
            } catch (Exception e) {
                log.error("read inputStream occurred errors:", e);
            } finally {
                this.banner = generateBanner(bannerText);
            }
        }

    }

    public String getBanner() {
        return banner;
    }

    // 显示成非ansi模式
    public String getPlainBanner() {
        return RenderUtil.ansiToPlainText(banner);
    }

    protected abstract String generateBanner(String bannerText);
}