package io.adana.infinite.gateway.controller;

import io.adana.infinite.gateway.config.RouteProperties;
import io.adana.infinite.gateway.service.RouteManageService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/gateway/routes")
@RequiredArgsConstructor
public class RouteController {

    private final RouteManageService routeManageService;
    private final RouteProperties routeProperties;

    @GetMapping
    public Flux<RouteDefinition> listRoutes() {
        log.info("查询所有路由");
        return routeManageService.getAllRoutes();
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<RouteDefinition>> getRoute(@PathVariable String id) {
        return routeManageService
                .getRouteById(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Mono<ResponseEntity<Boolean>> addRoute(@RequestBody RouteDefinition route) {
        log.info("新增路由: {}", route.getId());
        return routeManageService
                .addRoute(route)
                .map(ResponseEntity::ok)
                .onErrorResume(
                        e -> {
                            log.error("新增路由失败", e);
                            return Mono.just(ResponseEntity.internalServerError().body(false));
                        });
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<Boolean>> updateRoute(
            @PathVariable String id, @RequestBody RouteDefinition route) {
        log.info("更新路由: {}", id);
        route.setId(id);
        return routeManageService
                .updateRoute(route)
                .map(ResponseEntity::ok)
                .onErrorResume(
                        e -> {
                            log.error("更新路由失败", e);
                            return Mono.just(ResponseEntity.internalServerError().body(false));
                        });
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Boolean>> deleteRoute(@PathVariable String id) {
        log.info("删除路由: {}", id);
        return routeManageService
                .deleteRoute(id)
                .map(ResponseEntity::ok)
                .onErrorResume(
                        e -> {
                            log.error("删除路由失败", e);
                            return Mono.just(ResponseEntity.internalServerError().body(false));
                        });
    }

    @GetMapping("/status")
    public Mono<Map<String, Object>> getStatus() {
        return routeManageService.getRouteStatus();
    }

    @GetMapping("/config")
    public Mono<ResponseEntity<RouteProperties>> getConfig() {
        return Mono.just(ResponseEntity.ok(routeProperties));
    }
}
