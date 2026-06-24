package io.adana.infinite.framework.msg.common;

import java.lang.reflect.Method;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.expression.spel.support.StandardEvaluationContext;

/**
 * @author stanley
 * @description:
 * @date 2026-06-02 15:26
 * @version 1.0
 */
public record EvaluationData(StandardEvaluationContext context, Object result) {

    public static EvaluationData before(
            Method method, Object[] args, String[] parameterNames, BeanFactory beanFactory) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        context.setBeanResolver(new BeanFactoryResolver(beanFactory));
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                context.setVariable("p" + i, args[i]);
                context.setVariable("a" + i, args[i]);
                if (parameterNames != null && i < parameterNames.length) {
                    context.setVariable(parameterNames[i], args[i]);
                }
            }
        }
        context.setVariable("method", method);
        return new EvaluationData(context, null);
    }

    public EvaluationData withResult(Object result) {
        context.setVariable("result", result);
        return new EvaluationData(context, result);
    }
}
