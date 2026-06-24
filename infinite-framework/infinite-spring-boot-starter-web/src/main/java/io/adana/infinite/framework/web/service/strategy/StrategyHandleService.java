package io.adana.infinite.framework.web.service.strategy;

import io.adana.infinite.framework.web.annotation.StrategyHandleType;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.core.annotation.AnnotationUtils;

/**
 * @author sakura
 * @description:
 * @date 2025-02-27 17:16
 * @version 1.0
 */
public class StrategyHandleService<T, S> {

    private Map<String, StrategyBizHandleService<T, S>> businessHandlerMap;

    public void setBizHandleMap(List<StrategyBizHandleService<T, S>> orderHandlers) {
        businessHandlerMap =
                orderHandlers.stream()
                        .collect(
                                Collectors.toMap(
                                        orderHandler ->
                                                Objects.requireNonNull(
                                                                AnnotationUtils.findAnnotation(
                                                                        orderHandler.getClass(),
                                                                        StrategyHandleType.class))
                                                        .value(),
                                        v -> v,
                                        (v1, v2) -> v1));
    }

    public StrategyBizHandleService<T, S> businessHandleChooser(String value) {
        return businessHandlerMap.get(value);
    }
}
