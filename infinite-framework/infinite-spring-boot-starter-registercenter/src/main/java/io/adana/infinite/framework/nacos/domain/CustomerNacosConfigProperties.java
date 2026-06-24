package io.adana.infinite.framework.nacos.domain;

import io.adana.infinite.framework.nacos.enums.ConfigEnv;
import io.adana.infinite.framework.nacos.enums.EnvironmentEnum;
import io.adana.infinite.framework.nacos.factory.CustomerNacosFactory;
import io.adana.infinite.framework.nacos.service.CustomerNacosConfigService;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * 自定义 Nacos 配置属性，支持共享配置和扩展配置。
 *
 * @author sakura
 * @date 2022-08-19 17:44
 */
@Slf4j
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerNacosConfigProperties {

    private EnvironmentEnum env;

    private Boolean nacosEnabled = true;

    private String serverAddr;

    private String username;

    private String password;

    private String group = "DEFAULT_GROUP";

    private String prefix;

    private String fileExtension = "properties";

    private int timeout = 3000;

    private String endpoint;

    private String namespace;

    private String accessKey;

    private String secretKey;

    private String contextPath;

    private String clusterName;

    private String name;

    private List<Config> extConfigs;

    private List<Config> sharedConfigs;

    private CustomerNacosConfigService configService;

    /** 支持通过 String 设置（兼容 @Value 注入和 EnvironmentPostProcessor 手动赋值） */
    public void setEnv(String env) {
        if (StringUtils.isNotBlank(env)) {
            try {
                this.env = EnvironmentEnum.valueOf(env);
            } catch (IllegalArgumentException e) {
                log.warn("Unknown environment: {}", env);
                this.env = null;
            }
        }
    }

    public void setEnv(EnvironmentEnum env) {
        this.env = env;
    }

    /** 根据环境初始化共享配置和扩展配置 */
    public void envConfigInit() {
        if (this.env != null) {
            // 加载扩展配置
            List<Config> extConfigList =
                    assembleExtraConfigs(this.extConfigs, ConfigEnv::getExtendConfig);
            this.setExtConfigs(extConfigList);
            // 加载共享配置
            List<Config> sharedConfigList =
                    assembleExtraConfigs(this.sharedConfigs, ConfigEnv::getSharedConfig);
            this.setSharedConfigs(sharedConfigList);
        }
    }

    private List<Config> assembleExtraConfigs(
            List<Config> configs, Function<ConfigEnv, Config> mapper) {
        Map<String, Config> configMap = new LinkedHashMap<>(16);

        if (configs != null) {
            configs.forEach(ext -> configMap.put(ext.getId(), ext));
        } else {
            configs = new ArrayList<>();
        }

        if (this.env != null) {
            List<Config> newConfigs =
                    Arrays.stream(this.env.getConfigs())
                            .map(mapper)
                            .filter(Objects::nonNull)
                            .filter(ls -> StringUtils.isNotBlank(ls.getDataId()))
                            .collect(Collectors.toList());
            newConfigs.forEach(
                    ls -> {
                        String namespaceConfig = ls.getNamespace();
                        namespaceConfig =
                                StringUtils.isBlank(namespaceConfig)
                                        ? getNamespace()
                                        : namespaceConfig;
                        ls.namespace(namespaceConfig);
                    });

            configs.addAll(newConfigs);
        }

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
            if (StringUtils.isNotBlank(this.username)) {
                properties.put("username", this.username);
            }
            if (StringUtils.isNotBlank(this.password)) {
                properties.put("password", this.password);
            }
            properties.put("namespace", Objects.toString(this.namespace, ""));
            properties.put("accessKey", Objects.toString(this.accessKey, ""));
            properties.put("secretKey", Objects.toString(this.secretKey, ""));
            // 仅在 contextPath 非空时设置，否则让 Nacos Client 使用默认值 "/nacos"
            if (StringUtils.isNotBlank(this.contextPath)) {
                properties.put("contextPath", this.contextPath);
            }
            properties.put("clusterName", Objects.toString(this.clusterName, ""));
            String endpointStr = Objects.toString(this.endpoint, "");
            if (StringUtils.isNotBlank(endpointStr)) {
                if (endpointStr.contains(SymbolConstant.SYMBOL_COLON)) {
                    int index = endpointStr.indexOf(SymbolConstant.SYMBOL_COLON);
                    properties.put("endpoint", endpointStr.substring(0, index));
                    properties.put("endpointPort", endpointStr.substring(index + 1));
                } else {
                    properties.put("endpoint", endpointStr);
                }
            }
            // endpoint 为空时不设置，Nacos Client 会使用 serverAddr
            log.info(
                    "[NacosExtraConfig] Creating ConfigService with properties: serverAddr={}, namespace={}, username={}",
                    this.serverAddr,
                    this.namespace,
                    this.username);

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

        private String id;

        private String dataId;

        private String group = "DEFAULT_GROUP";

        private boolean refresh = false;

        private String namespace;

        public Config dataId(String dataId) {
            this.dataId = dataId;
            if (StringUtils.isNotBlank(dataId)) {
                this.id = UUID.randomUUID().toString();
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
