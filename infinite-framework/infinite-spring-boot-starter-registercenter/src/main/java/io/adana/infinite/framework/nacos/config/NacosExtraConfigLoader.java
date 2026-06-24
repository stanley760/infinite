package io.adana.infinite.framework.nacos.config;

import com.alibaba.cloud.nacos.NacosConfigProperties;
import io.adana.infinite.framework.nacos.client.CustomerNacosPropertySourceBuilder;
import io.adana.infinite.framework.nacos.domain.CustomerNacosConfigProperties;
import io.adana.infinite.framework.nacos.domain.NacosConstant;
import io.adana.infinite.framework.nacos.domain.SymbolConstant;
import io.adana.infinite.framework.nacos.service.CustomerNacosConfigService;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.env.CompositePropertySource;
import org.springframework.core.env.MapPropertySource;

/**
 * 加载 Nacos 额外配置（共享配置 + 扩展配置）。
 *
 * <p>在 Spring Boot 3.x 中，spring.config.import 负责加载主配置（应用名.yaml）， 此 Loader 在主上下文启动后加载
 * EnvironmentEnum 中定义的额外配置文件。
 *
 * @author sakura
 */
@Slf4j
public class NacosExtraConfigLoader {

    private final CustomerNacosConfigProperties customerNacosConfigProperties;
    private final NacosConfigProperties nacosConfigProperties;

    public NacosExtraConfigLoader(
            CustomerNacosConfigProperties customerNacosConfigProperties,
            NacosConfigProperties nacosConfigProperties) {
        this.customerNacosConfigProperties = customerNacosConfigProperties;
        this.nacosConfigProperties = nacosConfigProperties;
    }

    /**
     * 从 Nacos 加载共享配置和扩展配置，返回 CompositePropertySource。 由 NacosExtraConfigEnvironmentPreparedEvent
     * 调用。
     */
    public CompositePropertySource loadExtraConfigs() {
        CustomerNacosConfigService configService =
                this.customerNacosConfigProperties.configServiceInstance();
        if (null == configService) {
            log.error(
                    "[NacosExtraConfigLoader] No config service instance found, skip loading extra configs");
            return null;
        }

        CustomerNacosPropertySourceBuilder builder =
                new CustomerNacosPropertySourceBuilder(
                        configService, this.customerNacosConfigProperties.getTimeout());

        String name =
                NacosConstant.PROJECT_COMMON_NAME
                        + SymbolConstant.SYMBOL_UNDERLINE
                        + NacosConstant.NACOS;
        CompositePropertySource composite =
                new CompositePropertySource(StringUtils.upperCase(name));

        // 加载共享配置
        loadSharedConfigs(composite, builder);
        // 加载扩展配置
        loadExtConfigs(composite, builder);

        log.info(
                "[NacosExtraConfigLoader] Loaded extra configs: {}",
                composite.getPropertySources());
        return composite;
    }

    private void loadSharedConfigs(
            CompositePropertySource composite, CustomerNacosPropertySourceBuilder builder) {
        List<CustomerNacosConfigProperties.Config> sharedConfigs =
                customerNacosConfigProperties.getSharedConfigs();
        if (sharedConfigs != null && !sharedConfigs.isEmpty()) {
            for (CustomerNacosConfigProperties.Config config : sharedConfigs) {
                loadConfig(composite, builder, config);
            }
        }
    }

    private void loadExtConfigs(
            CompositePropertySource composite, CustomerNacosPropertySourceBuilder builder) {
        List<CustomerNacosConfigProperties.Config> extConfigs =
                customerNacosConfigProperties.getExtConfigs();
        if (extConfigs != null && !extConfigs.isEmpty()) {
            for (CustomerNacosConfigProperties.Config config : extConfigs) {
                loadConfig(composite, builder, config);
            }
        }
    }

    private void loadConfig(
            CompositePropertySource composite,
            CustomerNacosPropertySourceBuilder builder,
            CustomerNacosConfigProperties.Config config) {
        String dataId = config.getDataId();
        if (StringUtils.isBlank(dataId)) {
            return;
        }
        String fileExtension = dataId.substring(dataId.lastIndexOf(SymbolConstant.SYMBOL_DOT) + 1);
        String group = StringUtils.defaultIfBlank(config.getGroup(), NacosConstant.DEFAULT_GROUP);
        String namespace =
                StringUtils.defaultIfBlank(
                        customerNacosConfigProperties.getNamespace(), config.getNamespace());
        boolean refresh = config.isRefresh();

        try {
            MapPropertySource propertySource =
                    builder.build(dataId, group, namespace, fileExtension, refresh);
            if (propertySource != null && !propertySource.getSource().isEmpty()) {
                composite.addFirstPropertySource(propertySource);
                log.info(
                        "[NacosExtraConfigLoader] Loaded config: dataId={}, group={}, namespace={}",
                        dataId,
                        group,
                        namespace);
            }
        } catch (Exception e) {
            log.warn(
                    "[NacosExtraConfigLoader] Failed to load config: dataId={}, error={}",
                    dataId,
                    e.getMessage());
        }
    }
}
