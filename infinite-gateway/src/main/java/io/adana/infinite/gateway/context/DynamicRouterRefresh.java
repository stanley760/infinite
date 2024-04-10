package io.adana.infinite.gateway.context;

import com.alibaba.nacos.common.utils.JacksonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.gateway.event.RefreshRoutesEvent;
import org.springframework.cloud.gateway.route.InMemoryRouteDefinitionRepository;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * @author stanley
 * @version v1.0
 * @description dynamic router with applicationEventPublisherAware
 * @date 2023/10/17 21:14
 **/
@Slf4j
@Service
public class DynamicRouterRefresh implements ApplicationEventPublisherAware {


    private final InMemoryRouteDefinitionRepository definitionRepository;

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
     * @param definition List of Routes
     * @return {@link java.lang.Boolean}
     * @author stanley
     * @date 2023/10/17 21:45:12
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
     *
     * @param id router's id
     * @return {@link java.lang.Boolean}
     * @author stanley
     * @date 2023/10/17 22:49:51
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
     * @param definitions List of Routes
     * @return {@link java.lang.Boolean}
     * @author stanley
     * @date 2023/10/17 22:56:44
     */
    public Boolean updateRoute(List<RouteDefinition> definitions) {
        log.info("update routes in parameters: {}", JacksonUtils.toJson(definitions));

        definitionRepository.getRouteDefinitions()
                .filter(item -> !StringUtils.startsWith(item.getId(), "ReactiveCompositeDiscoveryClient_"))
                .doOnNext(routeDefinition -> {
                    deleteRoute(routeDefinition.getId());
                }).doAfterTerminate(() -> definitions.forEach(this::saveRoute)).subscribe();
        return true;
    }
}
