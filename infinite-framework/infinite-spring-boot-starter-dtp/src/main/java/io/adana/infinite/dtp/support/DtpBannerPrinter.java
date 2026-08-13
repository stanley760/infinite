package io.adana.infinite.dtp.support;

import io.adana.infinite.dtp.config.DtpProperties;
import lombok.extern.slf4j.Slf4j;

/**
 * 启动 Banner 打印器，容器就绪后输出 Infinite DTP 的 ASCII 图标、版本与仓库地址。
 * <p>
 * 通过 {@code dtp.enabled-banner=false} 关闭。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-13
 */
@Slf4j
public class DtpBannerPrinter {

    private static final String NAME = " :: Infinite Dynamic Thread Pool :: ";

    private static final String SITE = " :: https://github.com/stanley760 :: ";

    private static final String BANNER = "\n" +
            "  ___      _     _       _____              ___        _   \n" +
            " |_ _|_ __| |__ | | ___ |_   _|__ _ __ ___  / __|___ __| |__\n" +
            "  | || '__| '_ \\| |/ _ \\  | |/ __| '_ ` _ \\| |  / _ (_-< / /\n" +
            "  | || |  | |_) | |  __/  | |\\__ \\ | | | | | |_| (_)__/_/_/ \n" +
            " |___|_|  |_.__/|_|\\___|  |_||___/_| |_| |_|\\___\\___|      ";

    private final DtpProperties dtpProperties;

    public DtpBannerPrinter(DtpProperties dtpProperties) {
        this.dtpProperties = dtpProperties;
    }

    /**
     * 打印 Banner，受 {@code dtp.enabled-banner} 控制。
     */
    public void print() {
        if (dtpProperties != null && !dtpProperties.isEnabledBanner()) {
            return;
        }
        log.info(BANNER + "\n" + NAME + "\n :: version {} :: \n" + SITE, getVersion());
    }

    /**
     * 从 MANIFEST.MF 读取实现版本，读取失败回退 unknown。
     *
     * @return 版本号
     */
    private String getVersion() {
        try {
            Package pkg = DtpBannerPrinter.class.getPackage();
            if (pkg != null) {
                String v = pkg.getImplementationVersion();
                if (v != null && !v.isEmpty()) {
                    return v;
                }
            }
        } catch (Exception ignored) {
            // 读取版本失败，回退 unknown
        }
        return "unknown";
    }
}
