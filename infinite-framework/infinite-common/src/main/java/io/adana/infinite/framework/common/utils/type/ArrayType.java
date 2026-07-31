package io.adana.infinite.framework.common.utils.type;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.ser.BeanPropertyWriter;

/**
 * @author stanley
 */
public class ArrayType implements TypeStrategy {
    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        JavaType type = beanProperty.getType();
        if (type.isArrayType() || type.isCollectionLikeType()) {
            beanProperty.assignNullSerializer(
                    new ValueSerializer<>() {
                        @Override
                        public void serialize(
                                Object o,
                                JsonGenerator jsonGenerator,
                                SerializationContext serializerProvider) {
                            jsonGenerator.writeStartArray();
                            jsonGenerator.writeEndArray();
                        }
                    });
        }
    }
}
