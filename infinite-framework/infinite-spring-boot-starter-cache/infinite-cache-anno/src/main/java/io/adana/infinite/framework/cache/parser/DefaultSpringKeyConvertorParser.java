package io.adana.infinite.framework.cache.parser;

import io.adana.infinite.framework.cache.core.support.parser.DefaultKeyConvertorParser;
import java.util.function.Function;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/15 23:44
 */
public class DefaultSpringKeyConvertorParser extends DefaultKeyConvertorParser
        implements ApplicationContextAware {

    private ApplicationContext applicationContext;

    @Override
    public Function<Object, Object> parseKeyConvertor(String convertor) {
        String beanName = DefaultSpringEncoderParser.parseBeanName(convertor);
        if (beanName == null) {
            return super.parseKeyConvertor(convertor);
        } else {
            return (Function<Object, Object>) applicationContext.getBean(beanName);
        }
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
}
