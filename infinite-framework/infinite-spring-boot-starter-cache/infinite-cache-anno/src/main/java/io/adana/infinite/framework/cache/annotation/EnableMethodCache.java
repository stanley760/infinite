package io.adana.infinite.framework.cache.annotation;

import io.adana.infinite.framework.cache.config.ConfigSelector;
import java.lang.annotation.*;
import org.springframework.context.annotation.AdviceMode;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;

/**
 * Created on 2026/11/16.
 *
 * @author ss
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(ConfigSelector.class)
public @interface EnableMethodCache {

    /**
     * Indicate whether subclass-based (CGLIB) proxies are to be created as opposed to standard Java
     * interface-based proxies. The default is {@code false}. <strong> Applicable only if {@link
     * #mode()} is set to {@link AdviceMode#PROXY}</strong>.
     *
     * <p>Note that setting this attribute to {@code true} will affect <em>all</em> Spring-managed
     * beans requiring proxying, not just those marked with {@code @Cacheable}. For example, other
     * beans marked with Spring's {@code @Transactional} annotation will be upgraded to subclass
     * proxying at the same time. This approach has no negative impact in practice unless one is
     * explicitly expecting one type of proxy vs another, e.g. in tests.
     */
    boolean proxyTargetClass() default false;

    /**
     * Indicate how caching advice should be applied. The default is {@link AdviceMode#PROXY}.
     *
     * @see AdviceMode
     */
    AdviceMode mode() default AdviceMode.PROXY;

    /**
     * Indicate the ordering of the execution of the caching advisor when multiple advices are
     * applied at a specific joinpoint. The default is {@link Ordered#LOWEST_PRECEDENCE}. {@link
     * io.adana.infinite.framework.cache.config.CacheProxyConfiguration} see the method of Name is
     * cacheAdvisor.
     */
    int order() default Ordered.LOWEST_PRECEDENCE;

    /**
     * @see io.adana.infinite.framework.cache.config.CacheProxyConfiguration see the method of Name
     *     is cacheAdvisor.
     * @return {@link java.util.Arrays}
     */
    String[] basePackages();
}
