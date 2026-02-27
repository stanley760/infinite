package io.adana.infinite.framework.web.validator;

import io.adana.infinite.framework.common.utils.CommonUtil;
import io.adana.infinite.framework.common.validation.Mobile;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.apache.commons.lang3.StringUtils;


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
