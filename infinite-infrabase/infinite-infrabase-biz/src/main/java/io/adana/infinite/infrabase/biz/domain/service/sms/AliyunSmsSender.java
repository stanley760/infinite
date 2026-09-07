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
 * dysmsapi 专用 SDK）。core 4.6+ 使用 {@code setSys*} 新式 API，且 {@code setSysDomain} 直接指定产品域名，
 * 客户端跳过端点解析，无需 {@code DefaultProfile.addEndpoint} 手动注册。模板变量序列化为 JSON（{"code":"..."}）。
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
        DefaultProfile profile =
                DefaultProfile.getProfile(SMS_REGION, config.apiKey(), config.apiSecret());
        this.client = new DefaultAcsClient(profile);
    }

    @Override
    public void send(String mobile, String providerTemplateId, Map<String, String> params) {
        CommonRequest request = new CommonRequest();
        request.setSysProtocol(ProtocolType.HTTPS);
        request.setSysMethod(MethodType.POST);
        request.setSysProduct(SMS_PRODUCT);
        request.setSysVersion(SMS_VERSION);
        request.setSysAction(SMS_ACTION);
        request.setSysRegionId(SMS_REGION);
        // 直接指定产品域名，客户端跳过端点解析（无需 addEndpoint 注册）
        request.setSysDomain(SMS_DOMAIN);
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
