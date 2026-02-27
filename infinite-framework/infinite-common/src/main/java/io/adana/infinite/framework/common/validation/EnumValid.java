package io.adana.infinite.framework.common.validation;

import io.adana.infinite.framework.common.interfaces.ArrayValues;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * @author sakura
 */
@Target({
        ElementType.METHOD,
        ElementType.FIELD,
        ElementType.ANNOTATION_TYPE,
        ElementType.CONSTRUCTOR,
        ElementType.PARAMETER,
        ElementType.TYPE_USE
})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(
        validatedBy = {EnumValidator.class, EnumValidCollectionValidator.class}
)
public @interface EnumValid {

    /**
     * @return 实现 ArrayValuable 接口的类
     */
    Class<? extends ArrayValues<?>> value();

    String message() default "必须在指定范围 {value}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

}
