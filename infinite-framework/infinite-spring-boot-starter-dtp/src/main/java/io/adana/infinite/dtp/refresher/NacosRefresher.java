package io.adana.infinite.dtp.refresher;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.dtp.config.DtpProperties;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;

/**
 * Nacos 配置刷新器。
 *
 * <p>监听 Nacos 中 dtp 相关配置的变更，配置改变时解析为 {@link DtpProperties} 并触发注册中心刷新。 监听的 dataId / group 优先从 dtp
 * 配置读取，缺省时回退到 spring.cloud.nacos.config 的默认值。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class NacosRefresher extends AbstractRefresher {

    private static final Executor CALLBACK_EXECUTOR =
            Executors.newSingleThreadExecutor(
                    r -> {
                        Thread t = new Thread(r, "dtp-nacos-refresher");
                        t.setDaemon(true);
                        return t;
                    });

    private final NacosConfigManager nacosConfigManager;

    /** 监听的 dataId，默认 dtp */
    private final String dataId;

    /** 监听的 group，默认 DEFAULT_GROUP */
    private final String group;

    private volatile boolean started = false;

    public NacosRefresher(
            DtpProperties dtpProperties,
            Environment environment,
            NacosConfigManager nacosConfigManager) {
        super(dtpProperties, environment);
        this.nacosConfigManager = nacosConfigManager;
        this.dataId = environment.getProperty("infinite.dtp.nacos.data-id", "dtp");
        this.group =
                environment.getProperty(
                        "infinite.dtp.nacos.group",
                        environment.getProperty(
                                "spring.cloud.nacos.config.group", "DEFAULT_GROUP"));
    }

    @Override
    public String name() {
        return "nacos";
    }

    @Override
    public void start() {
        if (started || nacosConfigManager == null) {
            return;
        }
        try {
            // 注册监听器，Nacos 配置变更时回调 receiveConfigInfo
            nacosConfigManager
                    .getConfigService()
                    .addListener(
                            dataId,
                            group,
                            new Listener() {
                                @Override
                                public void receiveConfigInfo(String configInfo) {
                                    log.info(
                                            "DtpRefresher [nacos] receive config change, dataId: {}, group: {}",
                                            dataId,
                                            group);
                                    doRefresh(configInfo);
                                }

                                @Override
                                public Executor getExecutor() {
                                    return CALLBACK_EXECUTOR;
                                }
                            });
            started = true;
            log.info("DtpRefresher [nacos] started, dataId: {}, group: {}", dataId, group);
        } catch (NacosException e) {
            log.error("DtpRefresher [nacos] start failed, dataId: {}, group: {}", dataId, group, e);
        }
    }
}
