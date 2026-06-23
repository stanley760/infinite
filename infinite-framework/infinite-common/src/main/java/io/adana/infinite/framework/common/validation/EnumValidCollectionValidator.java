package io.adana.infinite.framework.common.validation;

import io.adana.infinite.framework.common.interfaces.ArrayValues;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.*;
import org.apache.commons.lang3.StringUtils;

/**
 * @author stanley
 */
public class EnumValidCollectionValidator implements ConstraintValidator<EnumValid, Collection<?>> {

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
    public boolean isValid(Collection<?> list, ConstraintValidatorContext context) {
        if (list == null) {
            return true;
        }
        // 校验通过
        if (new HashSet<>(values).containsAll(list)) {
            return true;
        }
        // 校验不通过，自定义提示语句
        context.disableDefaultConstraintViolation(); // 禁用默认的 message 的值
        context.buildConstraintViolationWithTemplate(
                        context.getDefaultConstraintMessageTemplate()
                                .replaceAll("\\{value}", StringUtils.join(list, ",")))
                .addConstraintViolation();
        return false;
    }
}
