package io.adana.infinite.framework.web.annotation;

import java.lang.annotation.*;
import org.springframework.stereotype.Service;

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
