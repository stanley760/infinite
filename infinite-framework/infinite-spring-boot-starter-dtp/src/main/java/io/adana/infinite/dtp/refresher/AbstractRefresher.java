package io.adana.infinite.dtp.refresher;

import io.adana.infinite.dtp.config.DtpProperties;
import io.adana.infinite.dtp.registry.DtpRegistry;
import java.util.Properties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.core.io.ByteArrayResource;

/**
 * 刷新器抽象基类，封装「原始配置文本 → DtpProperties → 注册中心刷新」的通用流程。
 *
 * <p>子类只需负责从各自配置源拿到最新配置文本（YAML/Properties），调用 {@link #doRefresh} 即可。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public abstract class AbstractRefresher implements Refresher {

    protected final DtpProperties dtpProperties;

    protected final org.springframework.core.env.Environment environment;

    protected final Binder binder;

    protected AbstractRefresher(
            DtpProperties dtpProperties, org.springframework.core.env.Environment environment) {
        this.dtpProperties = dtpProperties;
        this.environment = environment;
        // 用 Binder 将配置源绑定到 DtpProperties，复用 Spring Boot 的松散绑定
        this.binder = Binder.get(environment);
    }

    /**
     * 执行刷新：解析配置文本 → 绑定到 DtpProperties → 调注册中心刷新。
     *
     * @param configText 配置文本（YAML 格式，如 dtp: ...）
     */
    protected void doRefresh(String configText) {
        try {
            DtpProperties newProps = resolveProperties(configText);
            DtpRegistry.refresh(newProps);
            log.info(
                    "DtpRefresher [{}] refresh done, executors: {}",
                    name(),
                    newProps.getExecutors() == null ? 0 : newProps.getExecutors().size());
        } catch (Exception e) {
            log.error("DtpRefresher [{}] refresh failed", name(), e);
        }
    }

    /**
     * 将 YAML 文本绑定到新的 DtpProperties 实例。
     *
     * @param yamlText YAML 文本
     * @return 绑定后的 DtpProperties
     */
    protected DtpProperties resolveProperties(String yamlText) {
        if (yamlText == null || yamlText.trim().isEmpty()) {
            return new DtpProperties();
        }
        // 将 YAML 解析为 Properties，用 MapConfigurationPropertySource 包装
        // （它本身就是 ConfigurationPropertySource，可直接用于 Binder）
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ByteArrayResource(yamlText.getBytes()));
        Properties properties = factory.getObject();
        if (properties == null || properties.isEmpty()) {
            return new DtpProperties();
        }
        MapConfigurationPropertySource ps = new MapConfigurationPropertySource(properties);
        Binder refreshBinder = new Binder(ps);
        DtpProperties target = new DtpProperties();
        refreshBinder.bind("infinite.dtp", Bindable.ofInstance(target));
        return target;
    }
}
