package io.adana.infinite.common.web.context;

import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.Ordered;

/**
 * @author sakura
 * @date 2022-08-21 22：00
 */
public abstract class AbstractApplicationContextInitializer
        implements ApplicationContextInitializer<ConfigurableApplicationContext>, Ordered {

    protected AbstractApplicationContextInitializer() {
    }

    /**
     * Initialize the given application context.
     *
     * @param applicationContext  the application to configure
     */
    @Override
    public void initialize(@NotNull ConfigurableApplicationContext applicationContext) {
        // TODO
        // add a defined BeanFactoryPostProcessor.

        applicationContext.addBeanFactoryPostProcessor(null);
    }

    /**
     *
     *
     * @param applicationContext the application to configure
     * @param bean
     * @param beanName
     * @return  {@link java.lang.Object}
     */
    protected Object afterInitialization(ConfigurableApplicationContext applicationContext, Object bean, String beanName) {
        // nothing
        return bean;
    }

    /**
     * with the first object (with the lowest order value) having the highest
     * priority
     * @return {@link int}
     */
    @Override
    public int getOrder() {
        return HIGHEST_PRECEDENCE;
    }

}
