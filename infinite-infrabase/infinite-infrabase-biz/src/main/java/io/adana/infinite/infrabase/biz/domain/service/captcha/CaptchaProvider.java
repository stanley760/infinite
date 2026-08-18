package io.adana.infinite.infrabase.biz.domain.service.captcha;

import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaRespDTO;
import io.adana.infinite.framework.common.infrabase.captcha.enums.CaptchaTypeEnum;

/**
 * 验证码提供者抽象接口
 *
 * <p>当前实现：{@code SliderCaptchaProvider}（Redisson + JDK AWT 滑块）。 未来切换阿里云/腾讯云 SaaS 时，新增 {@code
 * AliyunCaptchaProvider} / {@code TencentCaptchaProvider} 并通过 {@code @ConditionalOnProperty}
 * 切换，调用方零改动。
 *
 * @author stanley
 */
public interface CaptchaProvider {

    /**
     * 获取支持的验证码类型
     *
     * @return 验证码类型
     */
    CaptchaTypeEnum supportType();

    /**
     * 生成验证码
     *
     * @param scene 业务场景
     * @return 验证码响应（key + 图片）
     */
    CaptchaRespDTO generate(String scene);

    /**
     * 校验验证码（一次性消费）
     *
     * @param scene 业务场景
     * @param captchaKey 验证码 key
     * @param answer 答案
     * @return true=校验通过
     */
    boolean verify(String scene, String captchaKey, String answer);
}
