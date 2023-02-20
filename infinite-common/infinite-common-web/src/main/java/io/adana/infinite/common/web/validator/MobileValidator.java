package io.adana.infinite.common.web.validator;

import io.adana.infinite.common.web.annotation.Mobile;
import io.adana.infinite.common.dependencies.utils.CommonUtil;
import org.apache.commons.lang3.StringUtils;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

/**
 * @author ywb
 * @description: valid the parameter which is required the mobile or not.
 * @datetime 2022-12-08 14:23
 * @version: 1.0
 */
public class MobileValidator implements ConstraintValidator<Mobile, String> {

    @Override
    public void initialize(Mobile annotation) {
        // do nothing
    }

    @Override
    public boolean isValid(String str, ConstraintValidatorContext ctx) {
        if (StringUtils.isBlank(str)) {
            return true;
        }
        return CommonUtil.validMobile(str);
    }
}
