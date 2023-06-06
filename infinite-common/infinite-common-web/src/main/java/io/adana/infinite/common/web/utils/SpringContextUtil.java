package io.adana.infinite.common.web.utils;

import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.web.exception.CommonWebException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 * @author ywb
 * @description: 获取bean对象
 * @datetime 2023-06-06 9:57
 * @version: 1.0
 */
@Component
public class SpringContextUtil implements ApplicationContextAware {

    private static ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        SpringContextUtil.applicationContext = applicationContext;
    }

    public static ApplicationContext getApplicationContext() {
        return applicationContext;
    }

    /**
     * get the object of Bean through its name.
     *
     * @param name Bean name
     * @return Bean
     */
    public static Object getBean(String name) {
        Asserts.isFalse(StringUtils.isBlank(name)).throwException(CommonWebException.GET_BEAN_NAME_ERROR);
        return getApplicationContext().getBean(name);
    }

    /**
     * get the Bean throught its class.
     *
     * @param clazz Bean Class
     * @param <T>   the type
     * @return Bean
     */
    public static <T> T getBean(Class<T> clazz) {
        return getApplicationContext().getBean(clazz);
    }

    /**
     * return the bean through the name and the class.
     *
     * @param name  Bean name
     * @param clazz Bean Class
     * @param <T>   the type
     * @return Bean
     */
    public static <T> T getBean(String name, Class<T> clazz) {
        return getApplicationContext().getBean(name, clazz);
    }
}