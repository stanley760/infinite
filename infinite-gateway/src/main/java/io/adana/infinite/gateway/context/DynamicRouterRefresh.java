package io.adana.infinite.gateway.context;

import com.alibaba.nacos.common.utils.JacksonUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.cloud.gateway.event.RefreshRoutesEvent;
import org.springframework.cloud.gateway.route.InMemoryRouteDefinitionRepository;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
public class DynamicRouterRefresh implements ApplicationEventPublisherAware {

    private final InMemoryRouteDefinitionRepository definitionRepository;
    private final Map<String, Long> routeVersionMap = new ConcurrentHashMap<>();
    private ApplicationEventPublisher eventPublisher;
    private volatile long lastUpdateTime = 0;

    public DynamicRouterRefresh(InMemoryRouteDefinitionRepository definitionRepository) {
        this.definitionRepository = definitionRepository;
    }

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.eventPublisher = applicationEventPublisher;
    }

    public Boolean saveRoute(RouteDefinition definition) {
        if (definition == null || StringUtils.isBlank(definition.getId())) {
            log.warn("路由定义为空或ID为空，跳过保存");
            return false;
        }

        try {
            log.debug("保存路由: id={}, uri={}", definition.getId(), definition.getUri());
            definitionRepository
                    .save(Mono.just(definition))
                    .doAfterTerminate(
                            () -> {
                                this.eventPublisher.publishEvent(new RefreshRoutesEvent(this));
                                routeVersionMap.put(definition.getId(), System.currentTimeMillis());
                                log.debug("路由保存成功: {}", definition.getId());
                            })
                    .subscribe();
            return true;
        } catch (Exception e) {
            log.error("保存路由失败: id={}", definition.getId(), e);
            return false;
        }
    }

    public Boolean deleteRoute(String id) {
        if (StringUtils.isBlank(id)) {
            log.warn("路由ID为空，跳过删除");
            return false;
        }

        try {
            log.debug("删除路由: id={}", id);
            definitionRepository
                    .delete(Mono.just(id))
                    .doOnError(err -> log.error("删除路由失败: id={}", id, err))
                    .doAfterTerminate(
                            () -> {
                                this.eventPublisher.publishEvent(new RefreshRoutesEvent(this));
                                routeVersionMap.remove(id);
                                log.debug("路由删除成功: {}", id);
                            })
                    .subscribe();
            return true;
        } catch (Exception e) {
            log.error("删除路由异常: id={}", id, e);
            return false;
        }
    }

    public Boolean updateRoute(List<RouteDefinition> definitions) {
        if (definitions == null || definitions.isEmpty()) {
            log.warn("路由定义为空，跳过更新");
            return false;
        }

        log.info("开始更新路由，新路由数量: {}", definitions.size());
        long startTime = System.currentTimeMillis();

        try {
            Set<String> newRouteIds =
                    definitions.stream()
                            .map(RouteDefinition::getId)
                            .filter(StringUtils::isNotBlank)
                            .collect(Collectors.toSet());

            List<String> toDelete = new ArrayList<>();
            List<RouteDefinition> toAdd = new ArrayList<>();
            List<RouteDefinition> toUpdate = new ArrayList<>();

            definitionRepository
                    .getRouteDefinitions()
                    .filter(
                            item ->
                                    !Strings.CS.startsWith(
                                            item.getId(), "ReactiveCompositeDiscoveryClient_"))
                    .doOnNext(
                            routeDefinition -> {
                                String id = routeDefinition.getId();
                                if (!newRouteIds.contains(id)) {
                                    toDelete.add(id);
                                }
                            })
                    .subscribe();

            Map<String, RouteDefinition> existingRoutes = new HashMap<>();
            definitionRepository
                    .getRouteDefinitions()
                    .doOnNext(
                            routeDefinition -> {
                                if (!Strings.CS.startsWith(
                                        routeDefinition.getId(),
                                        "ReactiveCompositeDiscoveryClient_")) {
                                    existingRoutes.put(routeDefinition.getId(), routeDefinition);
                                }
                            })
                    .subscribe();

            for (RouteDefinition newRoute : definitions) {
                String id = newRoute.getId();
                if (existingRoutes.containsKey(id)) {
                    if (!isRouteEqual(existingRoutes.get(id), newRoute)) {
                        toUpdate.add(newRoute);
                    }
                } else {
                    toAdd.add(newRoute);
                }
            }

            log.info(
                    "路由变更统计 - 删除: {}, 新增: {}, 修改: {}",
                    toDelete.size(),
                    toAdd.size(),
                    toUpdate.size());

            for (String id : toDelete) {
                deleteRoute(id);
            }

            for (RouteDefinition route : toAdd) {
                saveRoute(route);
            }

            for (RouteDefinition route : toUpdate) {
                deleteRoute(route.getId());
                saveRoute(route);
            }

            lastUpdateTime = System.currentTimeMillis();
            long costTime = System.currentTimeMillis() - startTime;
            log.info("路由更新完成，总耗时: {}ms", costTime);

            return true;
        } catch (Exception e) {
            log.error("批量更新路由失败", e);
            return false;
        }
    }

    private boolean isRouteEqual(RouteDefinition oldRoute, RouteDefinition newRoute) {
        try {
            String oldJson = JacksonUtils.toJson(oldRoute);
            String newJson = JacksonUtils.toJson(newRoute);
            return Objects.equals(oldJson, newJson);
        } catch (Exception e) {
            log.warn("比较路由失败，默认视为不同", e);
            return false;
        }
    }

    public Map<String, Object> getRouteStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("totalRoutes", routeVersionMap.size());
        status.put("lastUpdateTime", lastUpdateTime);
        status.put("routeVersions", new HashMap<>(routeVersionMap));
        return status;
    }
}
