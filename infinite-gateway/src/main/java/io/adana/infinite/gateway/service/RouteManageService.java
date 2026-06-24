package io.adana.infinite.gateway.service;

import io.adana.infinite.gateway.config.RouteProperties;
import io.adana.infinite.gateway.context.DynamicRouterRefresh;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.InMemoryRouteDefinitionRepository;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RouteManageService {

    private final DynamicRouterRefresh dynamicRouterRefresh;
    private final InMemoryRouteDefinitionRepository repository;
    private final RouteProperties routeProperties;

    public Flux<RouteDefinition> getAllRoutes() {
        return repository.getRouteDefinitions();
    }

    public Mono<RouteDefinition> getRouteById(String id) {
        return repository
                .getRouteDefinitions()
                .filter(route -> Objects.equals(route.getId(), id))
                .next();
    }

    public Mono<Boolean> addRoute(RouteDefinition route) {
        return Mono.fromCallable(
                () -> {
                    if (routeProperties.isEnableValidation()) {
                        int currentSize =
                                Math.toIntExact(
                                        repository
                                                .getRouteDefinitions()
                                                .count()
                                                .blockOptional()
                                                .orElse(0L));
                        if (currentSize >= routeProperties.getMaxRoutes()) {
                            throw new IllegalStateException(
                                    "路由数量已达上限: " + routeProperties.getMaxRoutes());
                        }
                    }
                    return dynamicRouterRefresh.saveRoute(route);
                });
    }

    public Mono<Boolean> deleteRoute(String id) {
        return Mono.fromCallable(() -> dynamicRouterRefresh.deleteRoute(id));
    }

    public Mono<Boolean> updateRoute(RouteDefinition route) {
        return Mono.fromCallable(
                () -> {
                    dynamicRouterRefresh.deleteRoute(route.getId());
                    return dynamicRouterRefresh.saveRoute(route);
                });
    }

    public Mono<Map<String, Object>> getRouteStatus() {
        return Mono.fromCallable(dynamicRouterRefresh::getRouteStatus);
    }
}
