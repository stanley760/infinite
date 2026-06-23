package io.adana.infinite.framework.common.utils.type;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import java.io.IOException;
import org.apache.commons.lang3.StringUtils;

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
                    new JsonSerializer<>() {
                        @Override
                        public void serialize(
                                Object o,
                                JsonGenerator jsonGenerator,
                                SerializerProvider serializerProvider)
                                throws IOException {
                            jsonGenerator.writeString(StringUtils.EMPTY);
                        }
                    });
        }
    }
}
