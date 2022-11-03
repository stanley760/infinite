package io.adana.infinite.common.web.nacos.domain;

import cn.hutool.core.util.IdUtil;
import io.adana.infinite.common.web.domain.consts.NacosConstant;
import io.adana.infinite.common.web.domain.consts.SymbolConstant;
import io.adana.infinite.common.web.nacos.enums.ConfigEnv;
import io.adana.infinite.common.web.nacos.enums.EnvironmentEnum;
import io.adana.infinite.common.web.nacos.factory.CustomerNacosFactory;
import io.adana.infinite.common.web.nacos.service.CustomerNacosConfigService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * defined a property which add some fields customarily.
 * @author sakura
 * @date 2022-08-19 17:44
 */
@Slf4j
@Data
@Component
@ConfigurationProperties(NacosConstant.CLOUD_NACOS_CONFIG_PREFIX)
public class CustomerNacosConfigProperties {

    private EnvironmentEnum env;

    @Value("${spring.cloud.nacos.config.enabled:}")
    private Boolean nacosEnabled = true;

    @Value("${spring.cloud.nacos.config.server-addr:}")
    private String serverAddr;

    @Value("${spring.cloud.nacos.config.encode:}")
    private String encode;

    @Value("${spring.cloud.nacos.config.group:}")
    private String group = "DEFAULT_GROUP";

    @Value("${spring.cloud.nacos.config.prefix:}")
    private String prefix;

    @Value("${spring.cloud.nacos.config.file-extension:}")
    private String fileExtension = "properties";

    private int timeout = 3000;

    @Value("${spring.cloud.nacos.config.endpoint:}")
    private String endpoint;

    private String namespace;

    @Value("${spring.cloud.nacos.config.accessKey:}")
    private String accessKey;

    @Value("${spring.cloud.nacos.config.secretKey:}")
    private String secretKey;

    @Value("${spring.cloud.nacos.config.context-path:}")
    private String contextPath;

    @Value("${spring.cloud.nacos.config.cluster-name:}")
    private String clusterName;

    @Value("${spring.cloud.nacos.config.name:}")
    private String name;

    private String sharedDataids;

    private String refreshableDataids;

    private List<Config> extConfigs;

    private List<Config> sharedConfigs;

    private CustomerNacosConfigService configService;

    public CustomerNacosConfigProperties() {
        // TODO document why this constructor is empty
    }

    /**
     * the configuration inititation in different environment.
     */
    public void envConfigInit() {
        // TODO 赋值env时机
        if (this.env != null) {
            // load the extension configuration.
            getConfigSorted(this.extConfigs, ConfigEnv::getExtendConfig);
            // load the shared configuration.
            getConfigSorted(this.sharedConfigs, ConfigEnv::getSharedConfig);
        }
    }

    private void getConfigSorted(List<Config> configs, Function<ConfigEnv, Config> mapper) {
        Map<String, Config> configMap = new LinkedHashMap<>();
        if (configs != null) {
            configs.forEach(ext -> configMap.put(ext.getDataId(), ext));
        }
        configs = Arrays.stream(this.env.getConfigs()).map(mapper).collect(Collectors.toList());

        if (configMap.isEmpty()) {
            return;
        }
        for (int i = 0; i < configs.size(); i++) {
            Config config = configs.get(i);
            String id = config.getId();
            Config configObj = configMap.get(id);
            if (Objects.nonNull(configObj)) {
                configs.remove(i);
                configs.add(i, config);
                configMap.remove(id);
            }
        }
        Collection<Config> values = configMap.values();
        this.extConfigs.addAll(values);
    }

    public CustomerNacosConfigService configServiceInstance() {
        if (null != this.configService) {
            return this.configService;
        } else {
            Properties properties = new Properties();
            properties.put("serverAddr", Objects.toString(this.serverAddr, ""));
            properties.put("encode", Objects.toString(this.encode, ""));
            properties.put("namespace", Objects.toString(this.namespace, ""));
            properties.put("accessKey", Objects.toString(this.accessKey, ""));
            properties.put("secretKey", Objects.toString(this.secretKey, ""));
            properties.put("contextPath", Objects.toString(this.contextPath, ""));
            properties.put("clusterName", Objects.toString(this.clusterName, ""));
            String endpointStr = Objects.toString(this.endpoint, "");
            if (endpointStr.contains(SymbolConstant.SYMBOL_COLON)) {
                int index = endpointStr.indexOf(SymbolConstant.SYMBOL_COLON);
                properties.put("endpoint", endpointStr.substring(0, index));
                properties.put("endpointPort", endpointStr.substring(index + 1));
            } else {
                properties.put("endpoint", endpointStr);
            }

            try {
                this.configService = CustomerNacosFactory.createNacosConfigService(properties);
                return this.configService;
            } catch (Exception ex) {
                log.error("create config service error!properties={},e=,", this, ex);
                return null;
            }
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Config {

        /**
         * the data of which is an identification in config.
         */
        private String id;

        /**
         * the data id of extended configuration.
         */
        private String dataId;

        /**
         * the group of extended configuration, the default value is DEFAULT_GROUP.
         */
        private String group = "DEFAULT_GROUP";

        /**
         * whether to support dynamic refresh, the default does not support .
         */
        private boolean refresh = false;

        public Config dataId(String dataId) {
            this.dataId = dataId;
            if (StringUtils.isNotBlank(dataId)) {
                this.id = IdUtil.randomUUID();
            }
            return this;
        }

        public Config group(String group) {
            this.group = group;
            return this;
        }

        public Config refresh(Boolean refresh) {
            this.refresh = refresh;
            return this;
        }
    }
}
