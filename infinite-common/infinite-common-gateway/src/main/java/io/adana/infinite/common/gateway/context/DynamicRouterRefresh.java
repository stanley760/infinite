package io.adana.infinite.common.gateway.context;

import com.alibaba.fastjson2.JSON;
import org.apache.commons.lang.StringUtils;
import org.springframework.cloud.gateway.event.RefreshRoutesEvent;
import org.springframework.cloud.gateway.route.InMemoryRouteDefinitionRepository;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * @description dynamic router with applicationEventPublisherAware
 * @author stanley
 * @date 2023/10/17 21:14
 * @version v1.0
 **/
@Slf4j
@Service
public class DynamicRouterRefresh implements ApplicationEventPublisherAware {


    private InMemoryRouteDefinitionRepository definitionRepository;

    private ApplicationEventPublisher eventPublisher;

    public DynamicRouterRefresh(InMemoryRouteDefinitionRepository definitionRepository, ApplicationEventPublisher eventPublisher) {
        this.definitionRepository = definitionRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.eventPublisher = applicationEventPublisher;
    }

    /**
     * create a new route to list.
     *
     * @author stanley
     * @date 2023/10/17 21:45:12
     * @param definition  List of Routes
     * @return  {@link java.lang.Boolean}
     */
    public Boolean saveRoute(RouteDefinition definition) {
        try {
            definitionRepository.save(Mono.just(definition))
                    .doAfterTerminate(() -> this.eventPublisher
                            .publishEvent(new RefreshRoutesEvent(this))).subscribe();
            return true;
        } catch (Exception e) {
            log.error("save occured error:", e);
            return false;
        }
    }

    /**
     * delete the route
     * @author stanley
     * @date 2023/10/17 22:49:51
     * @param id router's id
     * @return  {@link java.lang.Boolean}
     */
    public Boolean deleteRoute(String id) {
        try {
            definitionRepository.delete(Mono.just(id))
                    .doOnError(err -> log.error("delete id:{} on error:", id, err))
                    .doAfterTerminate(() -> this.eventPublisher.publishEvent(new RefreshRoutesEvent(this))).subscribe();
            return true;
        } catch (Exception e) {
            log.error("the operate of deleting occured error:", e);
            return false;
        }

    }

    /**
     * update the route
     *
     * @author stanley
     * @date 2023/10/17 22:56:44
     * @param definitions List of Routes
     * @return {@link java.lang.Boolean}
     */
    public Boolean updateRoute(List<RouteDefinition> definitions) {
        log.info("update routes in parameters: {}", JSON.toJSONString(definitions));

        definitionRepository.getRouteDefinitions()
                .filter(item -> !StringUtils.startsWith(item.getId(), "ReactiveCompositeDiscoveryClient_"))
                .doOnNext(routeDefinition -> {
                    deleteRoute(routeDefinition.getId());
                }).doAfterTerminate(() -> definitions.forEach(this::saveRoute)).subscribe();
        return true;
    }
}
