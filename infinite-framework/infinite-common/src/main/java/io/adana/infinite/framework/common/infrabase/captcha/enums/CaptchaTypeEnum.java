package io.adana.infinite.framework.common.infrabase.captcha.enums;

/**
 * 验证码类型枚举
 *
 * <p>支持滑块、点选文字、普通图形验证码。未来可扩展行为验证（对接阿里云/腾讯云 SaaS）。
 *
 * @author stanley
 */
public enum CaptchaTypeEnum {
    /** 滑块验证码 */
    SLIDER,
    /** 点选文字验证码 */
    CLICK,
    /** 普通图形验证码（数字+字母） */
    IMAGE,
    /** 阿里云验证码 SaaS（预留，切换时不改调用方） */
    ALIYUN,
    /** 腾讯云验证码 SaaS（预留） */
    TENCENT
}
