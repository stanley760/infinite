package io.adana.infinite.framework.common.validation;

import io.adana.infinite.framework.common.interfaces.ArrayValues;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class EnumValidator implements ConstraintValidator<EnumValid, Object> {

    private List<?> values;

    @Override
    public void initialize(EnumValid annotation) {
        ArrayValues<?>[] values = annotation.value().getEnumConstants();
        if (values.length == 0) {
            this.values = Collections.emptyList();
        } else {
            this.values = Arrays.asList(values[0].array());
        }
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        // 为空时，默认不校验，即认为通过
        if (value == null) {
            return true;
        }
        // 校验通过
        if (values.contains(value)) {
            return true;
        }
        // 校验不通过，自定义提示语句
        context.disableDefaultConstraintViolation(); // 禁用默认的 message 的值
        context.buildConstraintViolationWithTemplate(
                        context.getDefaultConstraintMessageTemplate()
                                .replaceAll("\\{value}", values.toString()))
                .addConstraintViolation();
        return false;
    }
}
