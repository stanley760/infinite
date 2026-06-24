package io.adana.infinite.framework.lock.condition;

import io.adana.infinite.framework.common.domain.consts.CommonConfigConstant;
import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * @author sakura
 * @description: global condition which belongs etcd.
 * @date 2026-02-24 14:36
 * @version 1.0
 */
public class InfiniteEtcdCondition implements Condition {
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Environment env = context.getEnvironment();
        // the property which is "infinite.etcd.endpoints"
        return env.containsProperty(
                CommonConfigConstant.INFINITE_ETCD_PREFIX_NAME
                        .concat(SymbolConstant.SYMBOL_DOT)
                        .concat("endpoints"));
    }
}
