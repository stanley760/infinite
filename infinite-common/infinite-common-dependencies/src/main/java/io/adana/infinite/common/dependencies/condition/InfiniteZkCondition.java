package io.adana.infinite.common.dependencies.condition;

import io.adana.infinite.common.dependencies.domain.consts.CommonConfigConstant;
import io.adana.infinite.common.dependencies.domain.consts.SymbolConstant;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * @author sakura
 * @description: global condition which belongs zookeeper.
 * @datetime 2023-03-28 10:59
 * @version: 1.0
 */
public class InfiniteZkCondition implements Condition {

    /**
     * notes: the parameter metadata use on conditional of getting  the special annotation's field.
     *
     * @param context  the condition context
     * @param metadata the metadata of the {@link org.springframework.core.type.AnnotationMetadata class}
     *                 or {@link org.springframework.core.type.MethodMetadata method} being checked
     * @return {@link java.lang.Boolean}
     */
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Environment env = context.getEnvironment();
        // the property which is "infinite.zookeeper.zkServerNode"
        return env.containsProperty(CommonConfigConstant.INFINITE_ZK_PREFIX_NAME.concat(SymbolConstant.SYMBOL_DOT).concat("zkServerNode"));
    }
}
