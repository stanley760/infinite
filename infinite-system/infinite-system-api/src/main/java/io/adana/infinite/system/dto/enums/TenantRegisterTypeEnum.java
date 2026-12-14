package io.adana.infinite.system.dto.enums;

/**
 * 租户注册策略值对象
 *
 * <p>决定未登录用户能否在该租户下自助注册；由登录页的租户识别接口下发给前端，并在注册时由服务端强制校验。
 *
 * @author stanley
 */
public enum TenantRegisterTypeEnum {

    /** 开放注册：任何人识别出租户后即可注册 */
    OPEN(0, "开放注册"),

    /** 关闭注册：仅租户管理员可创建账号 */
    CLOSED(1, "关闭注册");

    private final int code;
    private final String description;

    TenantRegisterTypeEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public int getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /** 是否允许自助注册；未知取值按关闭处理（fail-closed） */
    public static boolean isOpen(Integer code) {
        return code != null && code == OPEN.code;
    }
}
