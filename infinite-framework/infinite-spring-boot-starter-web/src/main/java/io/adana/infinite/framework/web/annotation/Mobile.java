package io.adana.infinite.framework.web.annotation;


import io.adana.infinite.framework.web.validator.MobileValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;


import java.lang.annotation.*;

/**
 * @author sakura
 * @date 2022-12-08 14:30
 */
@Documented
@Constraint(
        validatedBy = {MobileValidator.class}
)
@Target({ElementType.METHOD, ElementType.FIELD, ElementType.ANNOTATION_TYPE, ElementType.CONSTRUCTOR, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface Mobile {

    /**
     * return a validate message
     *
     * @return {@link java.lang.String}
     */
    String message() default "must be a well-formed mobile number";

    /**
     * return different message in diffrent group
     *
     * @return {@link java.lang.Class}
     */
    Class<?>[] groups() default {};


    Class<? extends Payload>[] payload() default {};
}
