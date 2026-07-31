package io.adana.infinite.framework.common.utils.type;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.ser.BeanPropertyWriter;

/**
 * set the default value which used for class localDate or localDateTime
 *
 * @author stanley
 */
public class DateTimeType implements TypeStrategy {
    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        JavaType type = beanProperty.getType();
        if (type.isTypeOrSuperTypeOf(LocalDateTime.class)
                || type.isTypeOrSuperTypeOf(LocalDate.class)
                || type.isTypeOrSubTypeOf(Date.class)) {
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
