package io.adana.infinite.common.center.nacos.context;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.InstantiationAwareBeanPostProcessorAdapter;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.Map;

/**
 * @author sakura
 * @description: defined a general common configuration applicationContextInitializer for some middlewares
 * @datetime 2022-08-30 15:13
 * @version: 1.0
 */
public abstract class AbstractApplicationContextInitializer
        implements ApplicationContextInitializer<ConfigurableApplicationContext>, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AbstractApplicationContextInitializer.class);

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        applicationContext.getBeanFactory().addBeanPostProcessor(new InstantiationAwareBeanPostProcessorAdapter() {

            @Override
            public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
                return beforeInitialization(applicationContext, bean, beanName);
            }

            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                return afterInitiation(applicationContext, bean, beanName);
            }
        });
    }

    /**
     * the method which apply in bean's initialization.
     * @param applicationContext    {@see ConfigurableApplicationContext}
     * @param bean  the subclass.
     * @param beanName   the Object name.
     * @return {@link java.lang.Object}
     */
    protected Object beforeInitialization(ConfigurableApplicationContext applicationContext, Object bean, String beanName) {
        // do nothing here, the detail business can be implemented in child classes.
        return bean;
    }

    /**
     * apply its implemented classes to the function of defined business configurations.
     *
     * @param applicationContext @see #ConfigurableApplicationContext.
     * @param bean               the subclass.
     * @param beanName           the Object name.
     * @return {@link java.lang.Object}
     */
    protected Object afterInitiation(ConfigurableApplicationContext applicationContext, Object bean, String beanName) {
        ConfigurableEnvironment environment = applicationContext.getEnvironment();
        String[] activeProfiles = environment.getActiveProfiles();
        log.error("load the environment actives {}", activeProfiles[0]);

        Map<String, Object> system = environment.getSystemProperties();
        log.info("current environment info: JVM: {} | OS: {} - {} | PID: {}"
                , system.get("java.vm.name"), system.get("os.name"), system.get("os.arch"), system.get("PID"));
        return bean;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
