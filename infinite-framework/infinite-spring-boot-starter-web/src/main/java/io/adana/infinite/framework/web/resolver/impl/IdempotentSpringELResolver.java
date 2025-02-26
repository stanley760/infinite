package io.adana.infinite.framework.web.resolver.impl;

import io.adana.infinite.framework.common.utils.aop.AspectUtil;
import io.adana.infinite.framework.web.annotation.Idempotent;
import io.adana.infinite.framework.web.resolver.IdempotentResolver;
import org.aspectj.lang.JoinPoint;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.lang.reflect.Method;

/**
 * @author ywb
 * @description: implementing idempotent which it bases on springEL expression
 * @datetime 2023-10-18 17:41
 * @version: 1.0
 */
public class IdempotentSpringELResolver implements IdempotentResolver {


    /**
     * bases on springEL expression
     *
     * @param joinPoint  AOP aspector
     * @param idempotent the annotation of idempotence
     * @return {@link java.lang.String}
     */
    @Override
    public String resolve(JoinPoint joinPoint, Idempotent idempotent) {
        Method method = AspectUtil.getMethod(joinPoint);
        Object[] args = joinPoint.getArgs();

        return parseExpression(idempotent.argument(), method, args);
    }

    /**
     * parse the expression of springEL
     *
     * @param expression raw expression string
     * @param method     the current method with the annotation
     * @param args       the value
     * @return {@link java.lang.String}
     */
    private String parseExpression(String expression, Method method, Object[] args) {
        //获取被拦截方法参数名列表
        ParameterNameDiscoverer discoverer = new DefaultParameterNameDiscoverer();
        String[] paramNameArr = discoverer.getParameterNames(method);

        //SPEL解析
        ExpressionParser parser = new SpelExpressionParser();
        StandardEvaluationContext context = new StandardEvaluationContext();
        if (paramNameArr != null && paramNameArr.length > 0) {
            for (int i = 0; i < paramNameArr.length; i++) {
                context.setVariable(paramNameArr[i], args[i]);
            }
        }
        return parser.parseExpression(expression).getValue(context, String.class);
    }
}
