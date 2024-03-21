package io.adana.infinite.dependencies.utils.type;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;

import java.io.IOException;

public class ArrayType implements io.adana.infinite.dependencies.utils.type.TypeStrategy {
    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        JavaType type = beanProperty.getType();
        if (type.isArrayType() || type.isCollectionLikeType()) {
            beanProperty.assignNullSerializer(new JsonSerializer<Object>() {
                @Override
                public void serialize(Object o, JsonGenerator jsonGenerator,
                                      SerializerProvider serializerProvider) throws IOException {
                    jsonGenerator.writeStartArray();
                    jsonGenerator.writeEndArray();
                }
            });
        }
    }
}
