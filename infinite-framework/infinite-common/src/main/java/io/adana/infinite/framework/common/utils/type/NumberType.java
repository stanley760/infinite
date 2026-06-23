package io.adana.infinite.framework.common.utils.type;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import java.io.IOException;

/**
 * @author stanley
 */
public class NumberType implements TypeStrategy {
    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        JavaType type = beanProperty.getType();
        if (type.isTypeOrSubTypeOf(Integer.class)
                || type.isTypeOrSubTypeOf(Long.class)
                || type.isTypeOrSubTypeOf(Double.class)
                || type.isTypeOrSubTypeOf(Float.class)) {
            beanProperty.assignNullSerializer(
                    new JsonSerializer<>() {
                        @Override
                        public void serialize(
                                Object o,
                                JsonGenerator jsonGenerator,
                                SerializerProvider serializerProvider)
                                throws IOException {
                            jsonGenerator.writeNumber(0);
                        }
                    });
        }
    }
}
