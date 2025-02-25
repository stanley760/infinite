package io.adana.infinite.framework.lock.builder;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.util.Strings;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.BeanResolver;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * @author sakura
 * @description
 * @datetime 2023-03-16 15:58
 * @version: 1.0
 */
public class DefaultDistributedLockKeyBuilder implements java.io.adana.infinite.framework.lock.builder.DistributedLockKeyBuilder {

    private static final ParameterNameDiscoverer NAME_DISCOVERER = new DefaultParameterNameDiscoverer();

    private static final ExpressionParser PARSER = new SpelExpressionParser();

    private final BeanResolver beanResolver;

    public DefaultDistributedLockKeyBuilder(BeanFactory beanFactory) {
        this.beanResolver = new BeanFactoryResolver(beanFactory);
    }

    @Override
    public String assembleDistributedLockKey(ProceedingJoinPoint point, String... keys) {
        if (keys == null || keys.length < 1) {
            return Strings.EMPTY;
        }
        MethodSignature signature = (MethodSignature)point.getSignature();
        Method method = signature.getMethod();
        Object[] args = point.getArgs();
        // evaluation context
        StandardEvaluationContext ctx = new MethodBasedEvaluationContext(null, method, args, NAME_DISCOVERER);
        ctx.setBeanResolver(beanResolver);
        // create a new List.
        List<String> expressionKeys = new ArrayList<>(keys.length);
        for (String key : keys) {
            if (StringUtils.isBlank(key)) {
                continue;
            }
            String name = PARSER.parseExpression(key).getValue(ctx, String.class);
            expressionKeys.add(name);
        }
        return StringUtils.join(expressionKeys, SymbolConstant.SYMBOL_DOT);
    }
}
