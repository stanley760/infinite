package io.adana.infinite.infrabase.biz.domain.model.aggregate;

import lombok.Getter;
import lombok.Setter;

/**
 * 短信渠道聚合根
 *
 * <p>渠道 = 某厂商账号维度的配置（凭据 + 签名）。凭据以 Jasypt {@code ENC(...)} 密文存储， 仅在构建 Sender 时解密（{@code
 * SmsSenderFactory}）。
 *
 * @author stanley
 */
@Getter
public class SmsChannel {

    private Long id;

    @Setter private String name;

    /** 厂商：mock / aliyun / tencent */
    @Setter private String provider;

    /** 凭据（密文 ENC(...) 或开发明文） */
    @Setter private String apiKey;

    /** 密钥（密文 ENC(...) 或开发明文） */
    @Setter private String apiSecret;

    /** 腾讯云 SdkAppId（仅腾讯） */
    @Setter private String sdkAppId;

    @Setter private String signName;

    /** 状态：0-停用，1-启用 */
    @Setter private Integer status;

    @Setter private String remark;

    public boolean isEnabled() {
        return Integer.valueOf(1).equals(status);
    }

    /** 持久化层 insert 后回填ID */
    public void assignId(Long id) {
        this.id = id;
    }

    public static SmsChannel create(
            String name,
            String provider,
            String apiKey,
            String apiSecret,
            String sdkAppId,
            String signName,
            Integer status,
            String remark) {
        SmsChannel channel = new SmsChannel();
        channel.name = name;
        channel.provider = provider;
        channel.apiKey = apiKey;
        channel.apiSecret = apiSecret;
        channel.sdkAppId = sdkAppId;
        channel.signName = signName;
        channel.status = status;
        channel.remark = remark;
        return channel;
    }
}
