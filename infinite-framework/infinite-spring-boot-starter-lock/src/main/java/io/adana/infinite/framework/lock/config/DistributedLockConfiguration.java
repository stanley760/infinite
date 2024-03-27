package java.io.adana.infinite.framework.lock.config;

import java.io.adana.infinite.framework.lock.builder.DefaultDistributedLockKeyBuilder;
import java.io.adana.infinite.framework.lock.domain.DistributedLockProperties;
import java.io.adana.infinite.framework.lock.factory.DistributedLockFactory;
import java.io.adana.infinite.framework.lock.service.DistributedLockService;
import io.adana.infinite.framework.zookeeper.domain.ZookeeperProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.core.Ordered;

import java.util.List;

/**
 * @author sakura
 * @description:
 * @datetime 2023-03-14 14:47
 * @version: 1.0
 */
@AutoConfigureOrder(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@ComponentScan(basePackages = {"io.adana.infinite.common.lock.*"})
@EnableConfigurationProperties(value = {DistributedLockProperties.class, ZookeeperProperties.class})
public class DistributedLockConfiguration {

    private final DistributedLockProperties lockProperties;

    /**
     * defined a bean with the name is distributedLockFactory to spring container.
     *
     * @param services releated with different implementations.
     * @return {@link DistributedLockFactory}
     */
    @Bean("distributedLockFactory")
    @ConditionalOnMissingBean
    public DistributedLockFactory distributedLockFactory(List<DistributedLockService<?>> services) {
        DistributedLockFactory factory = new DistributedLockFactory();
        factory.setLockProperties(lockProperties);
        // transfer the parameter thought invoking the method
        factory.setLockServices(services);
        return factory;
    }


    /**
     * defined a bean with a parser from which're the annotation's properties.
     *
     * @param beanFactory {@link BeanFactory}
     * @return {@link DefaultDistributedLockKeyBuilder}
     */
    @Bean("defaultDistributedLockKeyBuilder")
    @ConditionalOnMissingBean
    public DefaultDistributedLockKeyBuilder defaultDistributedLockKeyBuilder(BeanFactory beanFactory) {
        return new DefaultDistributedLockKeyBuilder(beanFactory);
    }

}
