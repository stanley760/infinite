package io.adana.infinite.common.web.nacos.domain;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.config.ConfigService;
import io.adana.infinite.common.web.domain.consts.SymbolConstant;
import io.adana.infinite.common.web.nacos.enums.EnvironmentEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Properties;

/**
 * defined a property which add some fields customarily.
 * @author sakura
 * @date 2022-08-19 17:44
 */
@Slf4j
@Data
@Component
@NoArgsConstructor
@ConfigurationProperties(DefinedNacosConfigProperties.PREFIX)
public class DefinedNacosConfigProperties {

    /**
     * the yml settings which about a common prefix.
     */
    public static final String PREFIX = "spring.cloud.nacos.config";

    private EnvironmentEnum envs;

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

    private List<Config> configs;

    private ConfigService configService;

    public ConfigService configServiceInstance() {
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
            String endpoint = Objects.toString(this.endpoint, "");
            if (endpoint.contains(SymbolConstant.SYMBOL_COLON)) {
                int index = endpoint.indexOf(SymbolConstant.SYMBOL_COLON);
                properties.put("endpoint", endpoint.substring(0, index));
                properties.put("endpointPort", endpoint.substring(index + 1));
            } else {
                properties.put("endpoint", endpoint);
            }

            try {
                this.configService = NacosFactory.createConfigService(properties);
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
    @RequiredArgsConstructor
    public static class Config {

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
