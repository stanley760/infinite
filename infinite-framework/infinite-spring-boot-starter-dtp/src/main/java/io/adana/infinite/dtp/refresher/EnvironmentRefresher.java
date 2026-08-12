package io.adana.infinite.dtp.refresher;

import io.adana.infinite.dtp.config.DtpProperties;
import io.adana.infinite.dtp.registry.DtpRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

import java.util.Set;

/**
 * Spring Environment 刷新器。
 * <p>
 * 监听 {@link EnvironmentChangeEvent}（Spring Cloud Context 提供，{@code /actuator/refresh} 端点或
 * 配置中心变更会触发），当变更的 key 含有 {@code dtp.} 前缀时，重新绑定 DtpProperties 并刷新注册中心。
 * </p>
 * <p>
 * 适用场景：本地 application.yml 热更新、非 Nacos 配置中心、手动调用 refresh 端点。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class EnvironmentRefresher extends AbstractRefresher {

    private static final String DTP_PREFIX = "dtp.";

    private volatile boolean started = false;

    public EnvironmentRefresher(DtpProperties dtpProperties, Environment environment) {
        super(dtpProperties, environment);
    }

    @Override
    public String name() {
        return "environment";
    }

    @Override
    public void start() {
        // EnvironmentChangeEvent 通过 @EventListener 自动接收，无需额外注册
        started = true;
        log.info("DtpRefresher [environment] started, listening EnvironmentChangeEvent for keys prefixed with [{}]",
                DTP_PREFIX);
    }

    /**
     * 监听 Environment 变更事件，仅当变更的 key 涉及 dtp 时触发刷新。
     *
     * @param event 环境变更事件
     */
    @EventListener
    public void onEnvironmentChange(EnvironmentChangeEvent event) {
        if (!started) {
            return;
        }
        Set<String> keys = event.getKeys();
        if (keys == null || keys.isEmpty()) {
            return;
        }
        boolean dtpChanged = keys.stream().anyMatch(k -> k.startsWith(DTP_PREFIX));
        if (!dtpChanged) {
            return;
        }
        log.info("DtpRefresher [environment] receive EnvironmentChangeEvent, changed keys: {}", keys);
        // 直接从当前 Environment 重新绑定，无需配置文本
        DtpProperties newProps = new DtpProperties();
        binder.bind("dtp", Bindable.ofInstance(newProps));
        DtpRegistry.refresh(newProps);
        log.info("DtpRefresher [environment] refresh done");
    }
}
