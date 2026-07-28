package io.adana.infinite.framework.rpc.factory.dubbo;

import feign.Feign;
import feign.Target;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.ApplicationContext;
import org.springframework.util.ReflectionUtils;

/**
 * Dubbo、Feign整合类
 *
 * @author pangu
 */
@Slf4j
public class DubboFeignBuilder extends Feign.Builder {

    private ApplicationContext applicationContext;

    public DubboReference defaultReference;

    static final class DefaultReferenceClass {
        @DubboReference(check = false)
        String field;
    }

    public DubboFeignBuilder() {
        this.defaultReference =
                Objects.requireNonNull(
                                ReflectionUtils.findField(DefaultReferenceClass.class, "field"))
                        .getAnnotation(DubboReference.class);
    }

    /**
     * 设置 Spring ApplicationContext
     *
     * <p>由 {@code DubboFeignConfiguration} 在创建 Bean 时注入， 因为 {@code @Autowired} 在通过 {@code @Bean}
     * 方法返回的对象内部不生效。
     *
     * @param applicationContext Spring ApplicationContext
     */
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T target(Target<T> target) {
        ReferenceBeanBuilder referenceBeanBuilder = new ReferenceBeanBuilder();
        referenceBeanBuilder.setInterface(target.type());
        try {
            return (T) referenceBeanBuilder.build().getObject();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
