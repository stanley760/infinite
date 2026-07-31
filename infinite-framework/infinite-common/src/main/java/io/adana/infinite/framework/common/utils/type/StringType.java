package io.adana.infinite.framework.common.utils.type;

import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.ser.BeanPropertyWriter;

/**
 * the class used for the type of string.
 *
 * @author sakura
 */
public class StringType implements TypeStrategy {

    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        // set the default value is empty.
        JavaType type = beanProperty.getType();
        if (type.isTypeOrSubTypeOf(String.class)) {
            beanProperty.assignNullSerializer(
                    new ValueSerializer<>() {
                        @Override
                        public void serialize(
                                Object o,
                                JsonGenerator jsonGenerator,
                                SerializationContext serializerProvider) {
                            jsonGenerator.writeString(StringUtils.EMPTY);
                        }
                    });
        }
    }
}
