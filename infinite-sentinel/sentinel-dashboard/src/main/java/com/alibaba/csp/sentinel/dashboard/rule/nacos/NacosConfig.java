package com.alibaba.csp.sentinel.dashboard.rule.nacos;

import com.alibaba.nacos.api.PropertyKeyConst;
import com.alibaba.nacos.api.config.ConfigFactory;
import com.alibaba.nacos.api.config.ConfigService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Properties;

/**
 * Nacos ConfigService Bean 配置
 * nacos.server-addr、nacos.namespace、nacos.username、nacos.password 从 application.yml 读取
 * username/password 用于 Nacos 鉴权认证
 */
@Configuration
public class NacosConfig {

    @Value("${nacos.server-addr:127.0.0.1:8848}")
    private String serverAddr;

    @Value("${nacos.namespace:}")
    private String namespace;

    @Value("${nacos.username:}")
    private String username;

    @Value("${nacos.password:}")
    private String password;

    @Bean
    public ConfigService nacosConfigService() throws Exception {
        Properties properties = new Properties();
        properties.put(PropertyKeyConst.SERVER_ADDR, serverAddr);
        if (!namespace.isEmpty()) {
            properties.put(PropertyKeyConst.NAMESPACE, namespace);
        }
        if (!username.isEmpty()) {
            properties.put(PropertyKeyConst.USERNAME, username);
        }
        if (!password.isEmpty()) {
            properties.put(PropertyKeyConst.PASSWORD, password);
        }
        return ConfigFactory.createConfigService(properties);
    }
}
