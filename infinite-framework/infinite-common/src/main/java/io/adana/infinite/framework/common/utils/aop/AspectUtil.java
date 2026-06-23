package io.adana.infinite.framework.common.utils.aop;

import io.adana.infinite.framework.common.exception.ServerException;
import java.lang.reflect.Method;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;

/**
 * @author ywb
 * @description: the util about aspect poincut
 * @date 2023-10-20 17:47
 * @version 1.0
 */
public class AspectUtil {

    private AspectUtil() {}

    /**
     * get the info of method.
     *
     * @param joinPoint pointcut
     * @return {@link Method}
     */
    public static Method getMethod(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        // e
        if (!method.getDeclaringClass().isInterface()) {
            return method;
        }
        // an interface type
        try {
            return joinPoint
                    .getTarget()
                    .getClass()
                    .getDeclaredMethod(
                            joinPoint.getSignature().getName(), method.getParameterTypes());
        } catch (NoSuchMethodException e) {
            throw new ServerException("invoke the method occured error: ", e);
        }
    }
}
