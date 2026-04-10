package io.adana.infinite.gateway.config;

import com.alibaba.fastjson.JSON;
import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.gateway.context.DynamicRouterRefresh;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Properties;
import java.util.concurrent.Executor;

/**
 * @description dynamic route configuration
 * @author stanley
 * @date 2023/10/17 20:58
 * @version v1.0
 **/
@Slf4j
@Configuration
@RequiredArgsConstructor
public class DynamicRouteConfig {

    private final DynamicRouterRefresh dynamicRouteService;

    private ConfigService configService;
    @Value("${spring.cloud.nacos.discovery.server-addr}")
    private String nacosServerAddr;

    @Value("${spring.cloud.nacos.discovery.namespace:}")
    private String nacosNamespace;

    @Value("${spring.cloud.nacos.discovery.group:DEFAULT_GROUP}")
    private String nacosRouteGroup;

    @Value("${spring.cloud.nacos.username}")
    private String nacosUsername;

    @Value("${spring.cloud.nacos.password}")
    private String nacosPassword;

    @Value("${nacos.router.data.id}")
    private String nacosRouteDataId;

    @PostConstruct
    public void init() {
        log.info("gateway route init...");
        try {
            configService = initConfigService();
            if (configService == null) {
                log.warn("initConfigService fail");
                return;
            }
            String configInfo = configService.getConfig(nacosRouteDataId, nacosRouteGroup, 3000);
            log.info("获取网关当前配置:\r\n{}", configInfo);
            loadRoutes(configInfo);
        } catch (Exception e) {
            log.error("初始化网关路由时发生错误", e);
        }
        dynamicRouteByNacosListener(nacosRouteDataId, nacosRouteGroup);
    }

    public void loadRoutes(String configInfo){
        List<RouteDefinition> definitionList = JSON.parseArray(configInfo, RouteDefinition.class);
        if (!CollectionUtils.isEmpty(definitionList)) {
            dynamicRouteService.updateRoute(definitionList);
        }
    }

    /**
     * 监听Nacos下发的动态路由配置
     *
     * @param dataId nacos dataId
     * @param group group of nacos
     */
    public void dynamicRouteByNacosListener(String dataId, String group) {
        try {
            configService.addListener(dataId, group, new Listener() {
                @Override
                public void receiveConfigInfo(String configInfo) {
                    log.info("进行网关更新:\n\r{}", configInfo);
                    loadRoutes(configInfo);
                }

                @Override
                public Executor getExecutor() {
                    log.info("getExecutor\n\r");
                    return null;
                }
            });
        } catch (NacosException e) {
            log.error("从nacos接收动态路由配置出错!!!", e);
        }
    }

    /**
     * 初始化网关路由 nacos config
     *
     * @return {@link ConfigService}
     */
    private ConfigService initConfigService() {
        try {
            Properties properties = new Properties();
            properties.setProperty("serverAddr", nacosServerAddr);
            properties.setProperty("username", nacosUsername);
            properties.setProperty("password", nacosPassword);
            properties.setProperty("namespace", nacosNamespace);
            return configService = NacosFactory.createConfigService(properties);
        } catch (Exception e) {
            log.error("初始化网关路由时发生错误", e);
            return null;
        }
    }


}
