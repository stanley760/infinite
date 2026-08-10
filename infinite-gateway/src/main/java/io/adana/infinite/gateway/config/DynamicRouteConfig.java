package io.adana.infinite.gateway.config;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.adana.infinite.gateway.context.DynamicRouterRefresh;
import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/**
 * @author stanley
 */
@Slf4j
@Configuration
public class DynamicRouteConfig {

    private final DynamicRouterRefresh dynamicRouteService;
    private final RouteProperties routeProperties;

    private ConfigService configService;

    private final String nacosServerAddr;
    private final String nacosNamespace;
    private final String nacosRouteGroup;
    private final String nacosUsername;
    private final String nacosPassword;

    private static final Executor LISTENER_EXECUTOR =
            Executors.newSingleThreadExecutor(
                    r -> {
                        Thread thread = new Thread(r, "nacos-route-listener");
                        thread.setDaemon(true);
                        return thread;
                    });

    private final Map<String, List<RouteDefinition>> routeCacheByGroup = new ConcurrentHashMap<>();

    public DynamicRouteConfig(
            DynamicRouterRefresh dynamicRouteService,
            RouteProperties routeProperties,
            @org.springframework.beans.factory.annotation.Value("${spring.cloud.nacos.server-addr}")
                    String nacosServerAddr,
            @org.springframework.beans.factory.annotation.Value(
                            "${spring.cloud.nacos.discovery.namespace}")
                    String nacosNamespace,
            @org.springframework.beans.factory.annotation.Value(
                            "${spring.cloud.nacos.discovery.group:DEFAULT_GROUP}")
                    String nacosRouteGroup,
            @org.springframework.beans.factory.annotation.Value("${spring.cloud.nacos.username}")
                    String nacosUsername,
            @org.springframework.beans.factory.annotation.Value("${spring.cloud.nacos.password}")
                    String nacosPassword) {
        this.dynamicRouteService = dynamicRouteService;
        this.routeProperties = routeProperties;
        this.nacosServerAddr = nacosServerAddr;
        this.nacosNamespace = nacosNamespace;
        this.nacosRouteGroup = nacosRouteGroup;
        this.nacosUsername = nacosUsername;
        this.nacosPassword = nacosPassword;
    }

    @PostConstruct
    public void init() {
        log.info("========== 网关动态路由初始化开始 ==========");
        log.info("基础路由组: {}, 动态路由组: {}", nacosRouteGroup, routeProperties.getNacosGroup());

        try {
            configService = initConfigService();
            if (configService == null) {
                log.error("初始化Nacos ConfigService失败，动态路由功能不可用");
                return;
            }

            loadRoutesFromMultipleGroups();

            log.info("========== 网关动态路由初始化成功 ==========");
        } catch (Exception e) {
            log.error("初始化网关路由时发生错误", e);
        }

        registerListenersForAllGroups();
    }

    private void loadRoutesFromMultipleGroups() {
        List<RouteDefinition> allRoutes = new ArrayList<>();

        if (StringUtils.hasText(nacosRouteGroup)) {
            log.info("从基础路由组 [{}] 加载路由", nacosRouteGroup);
            List<RouteDefinition> baseRoutes =
                    loadRoutesFromGroup(routeProperties.getNacosDataId(), nacosRouteGroup);
            if (baseRoutes != null && !baseRoutes.isEmpty()) {
                allRoutes.addAll(baseRoutes);
                routeCacheByGroup.put(nacosRouteGroup, baseRoutes);
                log.info("基础路由组加载了 {} 条路由", baseRoutes.size());
            }
        }

        String dynamicGroup = routeProperties.getNacosGroup();
        if (StringUtils.hasText(dynamicGroup) && !dynamicGroup.equals(nacosRouteGroup)) {
            log.info("从动态路由组 [{}] 加载路由", dynamicGroup);
            List<RouteDefinition> dynamicRoutes =
                    loadRoutesFromGroup(routeProperties.getNacosDataId(), dynamicGroup);
            if (dynamicRoutes != null && !dynamicRoutes.isEmpty()) {
                allRoutes.addAll(dynamicRoutes);
                routeCacheByGroup.put(dynamicGroup, dynamicRoutes);
                log.info("动态路由组加载了 {} 条路由", dynamicRoutes.size());
            }
        }

        if (!allRoutes.isEmpty()) {
            log.info("合并所有路由，总计 {} 条", allRoutes.size());
            boolean success = dynamicRouteService.updateRoute(allRoutes);
            if (!success) {
                log.error("路由更新失败");
            }
        } else {
            log.warn("未从任何Group加载到路由配置");
        }
    }

    private List<RouteDefinition> loadRoutesFromGroup(String dataId, String group) {
        try {
            String configInfo =
                    configService.getConfig(dataId, group, routeProperties.getTimeout());

            if (configInfo == null || configInfo.trim().isEmpty()) {
                log.warn("Nacos中未找到路由配置 [dataId={}, group={}]", dataId, group);
                return Collections.emptyList();
            }

            log.debug("从 [group={}] 获取配置:\n{}", group, configInfo);
            return parseRoutes(configInfo);
        } catch (Exception e) {
            log.error("从Group [{}] 加载路由失败", group, e);
            return Collections.emptyList();
        }
    }

    private List<RouteDefinition> parseRoutes(String configInfo) {
        if (configInfo == null || configInfo.trim().isEmpty()) {
            return Collections.emptyList();
        }

        try {
            List<RouteDefinition> definitionList =
                    JacksonUtil.parseToList(configInfo, RouteDefinition.class);

            if (routeProperties.isEnableValidation()) {
                if (definitionList != null
                        && definitionList.size() > routeProperties.getMaxRoutes()) {
                    log.error(
                            "路由数量 {} 超过最大限制 {}",
                            definitionList.size(),
                            routeProperties.getMaxRoutes());
                    return Collections.emptyList();
                }
            }

            if (CollectionUtils.isEmpty(definitionList)) {
                log.warn("解析后的路由列表为空");
                return Collections.emptyList();
            }

            return definitionList;
        } catch (Exception e) {
            log.error("解析路由配置失败，配置内容: {}", configInfo, e);
            return Collections.emptyList();
        }
    }

    private void registerListenersForAllGroups() {
        Set<String> groupsToListen = new HashSet<>();

        if (StringUtils.hasText(nacosRouteGroup)) {
            groupsToListen.add(nacosRouteGroup);
        }

        String dynamicGroup = routeProperties.getNacosGroup();
        if (StringUtils.hasText(dynamicGroup)) {
            groupsToListen.add(dynamicGroup);
        }

        for (String group : groupsToListen) {
            registerListener(routeProperties.getNacosDataId(), group);
        }

        log.info("已为 {} 个Group注册监听器: {}", groupsToListen.size(), groupsToListen);
    }

    private void registerListener(String dataId, String group) {
        try {
            configService.addListener(
                    dataId,
                    group,
                    new Listener() {
                        @Override
                        public void receiveConfigInfo(String configInfo) {
                            log.info("========== 接收到Nacos路由配置变更 [group={}] ==========", group);
                            long startTime = System.currentTimeMillis();

                            try {
                                List<RouteDefinition> newRoutes = parseRoutes(configInfo);
                                routeCacheByGroup.put(group, newRoutes);

                                mergeAndUpdateAllRoutes();

                                long costTime = System.currentTimeMillis() - startTime;
                                log.info(
                                        "========== 网关路由更新成功 [group={}], 耗时: {}ms ==========",
                                        group,
                                        costTime);
                            } catch (Exception e) {
                                long costTime = System.currentTimeMillis() - startTime;
                                log.error(
                                        "========== 网关路由更新异常 [group={}], 耗时: {}ms ==========",
                                        group,
                                        costTime,
                                        e);
                            }
                        }

                        @Override
                        public Executor getExecutor() {
                            return LISTENER_EXECUTOR;
                        }
                    });
            log.info("Nacos路由监听器注册成功 [dataId={}, group={}]", dataId, group);
        } catch (NacosException e) {
            log.error("注册Nacos路由监听器失败 [dataId={}, group={}]", dataId, group, e);
        }
    }

    private void mergeAndUpdateAllRoutes() {
        List<RouteDefinition> allRoutes =
                routeCacheByGroup.values().stream()
                        .flatMap(List::stream)
                        .collect(Collectors.toList());

        if (!allRoutes.isEmpty()) {
            log.info("合并所有Group的路由，总计 {} 条", allRoutes.size());
            dynamicRouteService.updateRoute(allRoutes);
        }
    }

    private ConfigService initConfigService() {
        try {
            Properties properties = new Properties();
            properties.setProperty("serverAddr", nacosServerAddr);
            properties.setProperty("username", nacosUsername);
            properties.setProperty("password", nacosPassword);
            properties.setProperty("namespace", nacosNamespace);

            ConfigService service = NacosFactory.createConfigService(properties);
            log.info(
                    "Nacos ConfigService初始化成功 [serverAddr={}, namespace={}]",
                    nacosServerAddr,
                    nacosNamespace);
            return service;
        } catch (Exception e) {
            log.error("初始化Nacos ConfigService失败", e);
            return null;
        }
    }
}
