package io.adana.infinite.framework.web.annotation;

import org.springframework.stereotype.Service;

import java.lang.annotation.*;

/**
 * @author sakura
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Service
public @interface StrategyHandleType {

    String value();
}
