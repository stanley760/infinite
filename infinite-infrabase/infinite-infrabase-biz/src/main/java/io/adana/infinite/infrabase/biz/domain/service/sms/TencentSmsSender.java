package io.adana.infinite.infrabase.biz.domain.service.sms;

import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.tencentcloudapi.sms.v20190711.SmsClient;
import com.tencentcloudapi.sms.v20190711.models.SendSmsRequest;
import com.tencentcloudapi.sms.v20190711.models.SendSmsResponse;
import com.tencentcloudapi.sms.v20190711.models.SendStatus;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 腾讯云短信发送实现
 *
 * <p>使用 {@code sms.v20190711} API（聚合 SDK 4.0.11 仅含 v20190711 模型，不含 v20210111， 如需新版须改用 {@code
 * tencentcloud-sdk-java-sms} 专用包）； 与 v20210111 的参数名差异： {@code SmsSdkAppid}（小写 ppid）、{@code
 * Sign}、{@code TemplateID}，成功判定 {@code SendStatus.Code == "Ok"}。 手机号补 {@code +86} 前缀（E.164）；模板变量按
 * params 顺序传 {@code TemplateParamSet}。
 *
 * @author stanley
 */
@Slf4j
public class TencentSmsSender implements SmsSender {

    private static final String SMS_ENDPOINT = "sms.tencentcloudapi.com";

    private final SmsChannelConfig config;
    private final SmsClient client;

    public TencentSmsSender(SmsChannelConfig config) {
        this.config = config;
        Credential credential = new Credential(config.apiKey(), config.apiSecret());
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint(SMS_ENDPOINT);
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);
        String region = config.region() != null ? config.region() : "ap-guangzhou";
        this.client = new SmsClient(credential, region, clientProfile);
    }

    @Override
    public void send(String mobile, String providerTemplateId, Map<String, String> params) {
        SendSmsRequest request = new SendSmsRequest();
        // 腾讯云要求 E.164 格式，库内手机号为 11 位裸号
        request.setPhoneNumberSet(new String[] {"+86" + mobile});
        // v20190711 参数名：SmsSdkAppid / Sign / TemplateID（与 v20210111 大小写不同）
        request.setSmsSdkAppid(config.sdkAppId());
        request.setSign(config.signName());
        request.setTemplateID(providerTemplateId);
        request.setTemplateParamSet(params.values().toArray(new String[0]));

        SendSmsResponse response;
        try {
            response = client.SendSms(request);
        } catch (TencentCloudSDKException e) {
            throw new IllegalStateException("腾讯云短信调用失败: " + e.getMessage(), e);
        }
        SendStatus status = response.getSendStatusSet()[0];
        if (!"Ok".equals(status.getCode())) {
            throw new IllegalStateException(
                    "腾讯云短信发送失败: " + status.getMessage() + " (code=" + status.getCode() + ")");
        }
        log.info("[TencentSmsSender] 发送成功: mobile={}, template={}", mobile, providerTemplateId);
    }
}
