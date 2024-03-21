package io.adana.infinite.dependencies.utils.type;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import org.apache.commons.lang3.StringUtils;

import java.io.IOException;

/**
 *  the class used for the type of string.
 */
public class StringType implements io.adana.infinite.dependencies.utils.type.TypeStrategy {

    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        // set the default value is empty.
        JavaType type = beanProperty.getType();
        if (type.isTypeOrSubTypeOf(String.class)) {
            beanProperty.assignNullSerializer(new JsonSerializer<Object>() {
                @Override
                public void serialize(Object o, JsonGenerator jsonGenerator,
                                      SerializerProvider serializerProvider) throws IOException {
                    jsonGenerator.writeString(StringUtils.EMPTY);
                }
            });
        }
    }
}
