package io.adana.infinite.framework.msg.rocketmq.Utils;

import java.lang.annotation.Annotation;

/**
 * @author stanley
 * @version v1.0
 * @description common functions
 * @date 2026/01/05 11:24
 **/
public class MessageUtil {

    private MessageUtil() {
        throw new IllegalStateException("MessageUtil is an Utility class");
    }

    /**
     * 从注解数组中查找指定类型的注解
     */
    public static <T extends Annotation> T findAnnotation(Annotation[] annotations, Class<T> annotationType) {
        if (annotations == null) {
            return null;
        }
        for (Annotation annotation : annotations) {
            if (annotationType.isInstance(annotation)) {
                return annotationType.cast(annotation);
            }
        }
        return null;
    }
}
