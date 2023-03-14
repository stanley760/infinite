package io.adana.infinite.common.dependencies.utils;

import io.adana.infinite.common.dependencies.domain.consts.SymbolConstant;
import org.aopalliance.intercept.MethodInvocation;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.util.Strings;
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
 * @description: spel expression
 * @datetime 2023-03-14 17:23
 * @version: 1.0
 */
@SuppressWarnings("unchecked")
public class SpelExpUtil {

    private static final ParameterNameDiscoverer NAME_DISCOVERER = new DefaultParameterNameDiscoverer();

    private static final ExpressionParser PARSER = new SpelExpressionParser();

    /**
     * get the special key from spel expression
     *
     * @param invocation an invocation to a method, given to an interceptor upon method-call.
     * @param beanResolver A bean resolver can be registered with the evaluation context
     * @param parameters  the parameter of a method.
     * @return {@link String}
     */
    public static String getSpelExpressionKey(MethodInvocation invocation, BeanResolver beanResolver, String... parameters) {
        if (parameters == null || parameters.length < 1) {
            return Strings.EMPTY;
        }
        Method method = invocation.getMethod();
        Object[] args = invocation.getArguments();
        // evaluation context
        StandardEvaluationContext ctx = new MethodBasedEvaluationContext(null, method, args, NAME_DISCOVERER);
        ctx.setBeanResolver(beanResolver);
        // create a new List.
        List<String> expressionKeys = new ArrayList<>(parameters.length);
        for (String parameter : parameters) {
            if (StringUtils.isBlank(parameter)) {
                continue;
            }
            String key = PARSER.parseExpression(parameter).getValue(ctx, String.class);
            expressionKeys.add(key);
        }
        return StringUtils.join(expressionKeys, SymbolConstant.SYMBOL_DOT);
    }
}
