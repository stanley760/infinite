package io.adana.infinite.framework.common.utils.type;

import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;

/**
 * @author sakura
 * @date 2025/2/25 15:39
 */
public interface TypeStrategy {

    /**
     * deal different types if the value is null, and return the default value.
     *
     * @param beanProperty Base bean property
     */
    void dealTypeIfNull(BeanPropertyWriter beanProperty);
}
