package io.adana.infinite.common.web.context;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    /**
     * override the spi interface to be implemented by most
     * if not all application contexts.And more
     * @see # org.springframework.context.ConfigurableApplicationContext
     *
     * @param applicationContext the application to configure.
     */
    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        // call back the child class.
        afterInitiation(applicationContext, this, this.getClass().getName());
    }

    /**
     * apply its implemented classes to the function of defined business configurations.
     *
     * @param applicationContext    @see #ConfigurableApplicationContext.
     * @param bean      the subclass.
     * @param beanName  the Object name.
     */
    protected Object afterInitiation(ConfigurableApplicationContext applicationContext, Object bean, String beanName) {
        ConfigurableEnvironment environment = applicationContext.getEnvironment();
        String[] activeProfiles = environment.getActiveProfiles();
        log.error("the abstractApplicationContextInitializer load the environment which active {}", activeProfiles[0]);

        Map<String, Object> system = environment.getSystemProperties();
        log.info("current environment info: JVM: {} | OS: {} - {} | PID: {}"
                , system.get("java.vm.name"),system.get("os.name"), system.get("os.arch"), system.get("PID"));
        return bean;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
