package io.adana.infinite.dependencies.utils.type;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * set the default value which used for class localDate or localDateTime
 */
public class DateTimeType implements io.adana.infinite.dependencies.utils.type.TypeStrategy {
    @Override
    public void dealTypeIfNull(BeanPropertyWriter beanProperty) {
        JavaType type = beanProperty.getType();
        if (type.isTypeOrSuperTypeOf(LocalDateTime.class) || type.isTypeOrSuperTypeOf(LocalDate.class)
            || type.isTypeOrSubTypeOf(DateTime.class) || type.isTypeOrSubTypeOf(Date.class)) {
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
