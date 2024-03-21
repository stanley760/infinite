package io.adana.infinite.dependencies.utils.type;

import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;

/**
 * @author sakura
 * @date 2022-08-01 11:00
 */
public class TypeDealContext {

    private io.adana.infinite.dependencies.utils.type.TypeStrategy typeStrategy;

    public TypeDealContext(io.adana.infinite.dependencies.utils.type.TypeStrategy typeStrategy) {
        this.typeStrategy = typeStrategy;
    }

    /**
     * deal with the type of params.
     * @param beanProperty
     */
    public void dealType(BeanPropertyWriter beanProperty) {
        typeStrategy.dealTypeIfNull(beanProperty);
    }
}
