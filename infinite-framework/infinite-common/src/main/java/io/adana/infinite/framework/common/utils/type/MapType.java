package io.adana.infinite.framework.common.utils.type;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.ser.BeanPropertyWriter;

/**
 * @author sakura
 * @version 1.0
 * @date 2025/02/25 15:46
 */
public class MapType implements TypeStrategy {
    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        JavaType type = beanProperty.getType();
        if (type.isMapLikeType()) {
            beanProperty.assignNullSerializer(
                    new ValueSerializer<>() {
                        @Override
                        public void serialize(
                                Object o,
                                JsonGenerator jsonGenerator,
                                SerializationContext serializerProvider) {
                            jsonGenerator.writeStartObject();
                            jsonGenerator.writeEndObject();
                        }
                    });
        }
    }
}
