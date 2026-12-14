package io.adana.infinite.system.common.exception;

import io.adana.infinite.framework.common.domain.enums.ResultCodeEnum;
import io.adana.infinite.framework.common.exception.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 租户统一处理异常
 *
 * @author stanley
 * @version 1.0
 * @date 2026-07-23 17:22
 */
@Getter
@AllArgsConstructor
public enum TenantException implements ResultCode {
    TENANT_NOT_EXISTS(ResultCodeEnum.RESULT_NOT_FOUND, "the tenant is not found."),

    TENANT_DISABLE(ResultCodeEnum.REQUEST_PARAM_ERROR, "名字为【{0}】的租户已被禁用"),
    TENANT_EXPIRE(ResultCodeEnum.REQUEST_PARAM_ERROR, "名字为【{0}】的租户已过期"),
    TENANT_USER_COUNT_MAX(ResultCodeEnum.REQUEST_PARAM_ERROR, "租户账号数量已达上限：{0}"),

    /** 编码格式非法与编码不存在共用同一文案，避免把编码规则变成枚举探针 */
    TENANT_CODE_NOT_FOUND(4020, "企业代码不存在，请检查后重试"),
    TENANT_DOMAIN_NOT_FOUND(4021, "当前访问域名未绑定任何企业"),
    TENANT_REGISTER_CLOSED(4022, "该企业未开放注册，请联系企业管理员创建账号"),
    TENANT_CODE_EXISTS(4023, "租户编码已存在"),
    TENANT_CODE_INVALID(4030, "企业代码不合法或为平台保留词"),
    TENANT_NAME_EXISTS(4024, "租户名称已存在"),
    TENANT_PACKAGE_NOT_EXISTS(4025, "租户套餐不存在或已停用"),
    TENANT_PACKAGE_IN_USE(4026, "套餐正被租户使用，不能删除"),
    TENANT_PACKAGE_NAME_EXISTS(4027, "套餐名称已存在"),
    TENANT_IS_SYSTEM(4028, "系统内置租户不允许该操作"),
    TENANT_FEATURE_DISABLED(4029, "租户功能未开启，无法管理租户"),
    ;

    private final int code;

    private final String msg;

    TenantException(ResultCodeEnum resultCode, String msg) {
        // 委托 @AllArgsConstructor 生成的 (code, msg) 构造器
        this(
                resultCode.getCode(),
                msg != null && !msg.trim().isEmpty() ? msg : resultCode.getMsg());
    }
}
