package io.adana.infinite.framework.cache.core.support.spring;

import io.adana.infinite.framework.cache.core.support.java.JavaValueDecoder;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import org.springframework.core.ConfigurableObjectInputStream;

/**
 * @author stanley
 * @description:
 * @date 2025-05-27 15:16
 * @version 1.0
 */
public class SpringJavaValueDecoder extends JavaValueDecoder {

    public static final SpringJavaValueDecoder INSTANCE = new SpringJavaValueDecoder(true);

    public SpringJavaValueDecoder(boolean useIdentityNumber) {
        super(useIdentityNumber);
    }

    @Override
    protected ObjectInputStream createObjectInputStream(ByteArrayInputStream in)
            throws IOException {
        return new ConfigurableObjectInputStream(
                in, Thread.currentThread().getContextClassLoader());
    }
}
