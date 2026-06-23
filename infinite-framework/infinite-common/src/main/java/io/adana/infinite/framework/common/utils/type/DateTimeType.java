package io.adana.infinite.framework.common.utils.type;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;
import org.apache.commons.lang3.StringUtils;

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
