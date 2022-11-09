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
@Component
@ConfigurationProperties(NacosConstant.CLOUD_NACOS_CONFIG_PREFIX)
public class CustomerNacosConfigProperties {

    @Value("${spring.profiles.active:}")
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

    /**
     * 该属性已弃用，建议仅在开发环境使用
     */
    private String refreshableDataids;

    private List<Config> extConfigs;

    private List<Config> sharedConfigs;

    private CustomerNacosConfigService configService;

    public CustomerNacosConfigProperties() {
        // document why this constructor is empty
    }

    /**
     * the configuration inititation in different environment.
     */
    public void envConfigInit() {
        // set value through the annotation of @Value.
        if (this.env != null) {
            // load the extension configuration.
            List<Config> extConfigList = assembleExtraConfigs(this.extConfigs, ConfigEnv::getExtendConfig);
            this.setExtConfigs(extConfigList);
            // load the shared configuration.
            List<Config> sharedConfigList = assembleExtraConfigs(this.sharedConfigs, ConfigEnv::getSharedConfig);
            this.setSharedConfigs(sharedConfigList);
        }
    }

    /**
     * get all configuration files
     *
     * @param configs   different configures.
     * @param mapper    different type mapper.
     */
    private List<Config> assembleExtraConfigs(List<Config> configs, Function<ConfigEnv, Config> mapper) {
        Map<String, Config> configMap = new LinkedHashMap<>(16);

        if (configs != null) {
            configs.forEach(ext -> configMap.put(ext.getId(), ext));
        } else {
            configs = new ArrayList<>();
        }

        List<Config> newConfigs = Arrays.stream(this.env.getConfigs()).map(mapper).filter(ls -> Objects.nonNull(ls.getDataId())).collect(Collectors.toList());
        newConfigs.forEach(ls -> {
            String namespaceConfig = ls.getNamespace();
            namespaceConfig = StringUtils.isBlank(namespaceConfig) ? getNamespace() : namespaceConfig;
            // ovrride the Config's property which is namespace.
            ls.namespace(namespaceConfig);
            String dataId = ls.getDataId();
            boolean refresh = ls.refresh;
            // refresh configurations dynamically
            if (StringUtils.isNotBlank(this.refreshableDataids) && !refresh && this.refreshableDataids.contains(dataId)) {
                ls.refresh(Boolean.TRUE);
            }
        });

        configs.addAll(newConfigs);

        if (configMap.isEmpty()) {
            return configs;
        }
        for (int i = 0; i < configs.size(); i++) {
            Config config = configs.get(i);
            String id = config.getId();
            Config configObj = configMap.get(id);
            if (Objects.nonNull(configObj)) {
                configs.remove(config);
                configs.add(i, config);
                configMap.remove(id);
            }
        }

        Collection<Config> values = configMap.values();
        configs.addAll(values);
        return configs;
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

    public EnvironmentEnum getEnv() {
        return env;
    }

    public void setEnv(EnvironmentEnum env) {
        this.env = env;
    }

    public Boolean getNacosEnabled() {
        return nacosEnabled;
    }

    public void setNacosEnabled(Boolean nacosEnabled) {
        this.nacosEnabled = nacosEnabled;
    }

    public String getServerAddr() {
        return serverAddr;
    }

    public void setServerAddr(String serverAddr) {
        this.serverAddr = serverAddr;
    }

    public String getEncode() {
        return encode;
    }

    public void setEncode(String encode) {
        this.encode = encode;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getPrefix() {
        return prefix;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix;
    }

    public String getFileExtension() {
        return fileExtension;
    }

    public void setFileExtension(String fileExtension) {
        this.fileExtension = fileExtension;
    }

    public int getTimeout() {
        return timeout;
    }

    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getContextPath() {
        return contextPath;
    }

    public void setContextPath(String contextPath) {
        this.contextPath = contextPath;
    }

    public String getClusterName() {
        return clusterName;
    }

    public void setClusterName(String clusterName) {
        this.clusterName = clusterName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSharedDataids() {
        return sharedDataids;
    }

    public void setSharedDataids(String sharedDataids) {
        this.sharedDataids = sharedDataids;
    }

    public String getRefreshableDataids() {
        return refreshableDataids;
    }

    public void setRefreshableDataids(String refreshableDataids) {
        this.refreshableDataids = refreshableDataids;
    }

    public List<Config> getExtConfigs() {
        return extConfigs;
    }

    public void setExtConfigs(List<Config> extConfigs) {
        this.extConfigs = extConfigs;
    }

    public List<Config> getSharedConfigs() {
        return sharedConfigs;
    }

    public void setSharedConfigs(List<Config> sharedConfigs) {
        this.sharedConfigs = sharedConfigs;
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

        private String namespace;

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

        public Config namespace(String namespace) {
            this.namespace = namespace;
            return this;
        }
    }
}
