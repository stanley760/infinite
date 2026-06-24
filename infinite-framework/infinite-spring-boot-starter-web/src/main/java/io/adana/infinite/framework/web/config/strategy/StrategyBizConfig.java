package io.adana.infinite.framework.web.config.strategy;

import io.adana.infinite.framework.web.service.strategy.StrategyBizHandleService;
import io.adana.infinite.framework.web.service.strategy.StrategyHandleService;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author sakura
 * @description: 策略模式配置类
 * @date 2025-02-27 17:27
 * @version 1.0
 */
@Configuration
public class StrategyBizConfig<S, T> {

    @Bean
    public StrategyHandleService<S, T> businessHandleChooser(
            List<StrategyBizHandleService<S, T>> businessHandlers) {
        StrategyHandleService<S, T> businessHandlerChooser = new StrategyHandleService<>();
        businessHandlerChooser.setBizHandleMap(businessHandlers);
        return businessHandlerChooser;
    }
}
