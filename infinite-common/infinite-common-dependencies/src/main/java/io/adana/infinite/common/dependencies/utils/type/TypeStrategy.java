package io.adana.infinite.common.dependencies.utils.type;

import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;

public interface TypeStrategy {

    /**
     * deal different types if the value is null, and return the default value.
     *
     * @param beanProperty  Base bean property
     *
     */
    void dealTypeIfNull(BeanPropertyWriter beanProperty);
}
