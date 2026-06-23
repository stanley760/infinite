package io.adana.infinite.framework.common.utils.type;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import java.io.IOException;

/**
 * @author sakura
 * @date 2025/02/25 15:46
 * @version 1.0
 */
public class MapType implements TypeStrategy {
    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        JavaType type = beanProperty.getType();
        if (type.isMapLikeType()) {
            beanProperty.assignNullSerializer(
                    new JsonSerializer<>() {
                        @Override
                        public void serialize(
                                Object o,
                                JsonGenerator jsonGenerator,
                                SerializerProvider serializerProvider)
                                throws IOException {
                            jsonGenerator.writeStartObject();
                            jsonGenerator.writeEndObject();
                        }
                    });
        }
    }
}
