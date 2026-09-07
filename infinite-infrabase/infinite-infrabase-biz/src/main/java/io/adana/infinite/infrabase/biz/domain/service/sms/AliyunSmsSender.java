package io.adana.infinite.infrabase.biz.domain.service.sms;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.aliyuncs.CommonRequest;
import com.aliyuncs.CommonResponse;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.http.ProtocolType;
import com.aliyuncs.profile.DefaultProfile;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 阿里云短信发送实现
 *
 * <p>经 {@code aliyun-java-sdk-core} 的 {@link CommonRequest} 通用 RPC 调用 {@code Dysmsapi} SendSms（无需
 * dysmsapi 专用 SDK）。注意本地 core 4.5.10 为旧式 API（{@code setVersion/setAction}，无 Sys 前缀）， 且需 {@link
 * DefaultProfile#addEndpoint} 手动注册产品端点。模板变量序列化为 JSON（{"code":"..."}）。
 *
 * <p>TODO: 升级 core 至 4.6+ 后可改用 setSys* 方法并移除手动端点注册。
 *
 * @author stanley
 */
@Slf4j
public class AliyunSmsSender implements SmsSender {

    private static final String SMS_REGION = "cn-hangzhou";
    private static final String SMS_PRODUCT = "Dysmsapi";
    private static final String SMS_DOMAIN = "dysmsapi.aliyuncs.com";
    private static final String SMS_VERSION = "2017-05-25";
    private static final String SMS_ACTION = "SendSms";

    private final SmsChannelConfig config;
    private final IAcsClient client;

    public AliyunSmsSender(SmsChannelConfig config) {
        this.config = config;
        try {
            // 旧版 core 未内置 Dysmsapi 端点映射，需手动注册（幂等，重复注册无害）
            DefaultProfile.addEndpoint(SMS_REGION, SMS_REGION, SMS_PRODUCT, SMS_DOMAIN);
        } catch (ClientException e) {
            throw new IllegalStateException("注册阿里云短信端点失败: " + e.getErrMsg(), e);
        }
        DefaultProfile profile =
                DefaultProfile.getProfile(SMS_REGION, config.apiKey(), config.apiSecret());
        this.client = new DefaultAcsClient(profile);
    }

    @Override
    public void send(String mobile, String providerTemplateId, Map<String, String> params) {
        CommonRequest request = new CommonRequest();
        request.setProtocol(ProtocolType.HTTPS);
        request.setMethod(MethodType.POST);
        request.setProduct(SMS_PRODUCT);
        request.setVersion(SMS_VERSION);
        request.setAction(SMS_ACTION);
        request.setRegionId(SMS_REGION);
        request.putQueryParameter("PhoneNumbers", mobile);
        request.putQueryParameter("SignName", config.signName());
        request.putQueryParameter("TemplateCode", providerTemplateId);
        request.putQueryParameter("TemplateParam", JSON.toJSONString(params));

        CommonResponse response;
        try {
            response = client.getCommonResponse(request);
        } catch (ClientException e) {
            throw new IllegalStateException("阿里云短信调用失败: " + e.getErrMsg(), e);
        }
        JSONObject body = JSON.parseObject(response.getData());
        if (!"OK".equalsIgnoreCase(body.getString("Code"))) {
            throw new IllegalStateException(
                    "阿里云短信发送失败: "
                            + body.getString("Message")
                            + " (code="
                            + body.getString("Code")
                            + ")");
        }
        log.info("[AliyunSmsSender] 发送成功: mobile={}, template={}", mobile, providerTemplateId);
    }
}
