package io.adana.infinite.infrabase.biz.domain.service.sms;

import io.adana.infinite.framework.common.infrabase.sms.enums.SmsSceneEnum;
import io.adana.infinite.infrabase.biz.infrastructure.config.SmsProperties;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

/**
 * 短信验证码领域服务
 *
 * <p>基于 Redisson（Redis）实现验证码的生成、存储、校验、一次性消费。 天然支持分布式多实例。 发送经 {@link
 * SmsSendDomainService}（模板编码化，渠道/模板由 DB 驱动热更新）。
 *
 * <ul>
 *   <li>验证码 6 位随机数字，TTL 10 分钟
 *   <li>发送频率限制：同一手机号 60 秒内仅能发送一次
 *   <li>校验：getAndDelete 原子操作，一次性消费
 *   <li>开发环境（{@code infinite.sms.mock=true}）固定验证码 1234，不发送真实短信
 * </ul>
 *
 * <p>TODO: 切换阿里云/腾讯云短信 SaaS：替换 {@link SmsSender} 实现即可，验证码生成/校验逻辑不变。
 *
 * @author stanley
 */
@Slf4j
@Service
public class SmsCodeDomainService {

    private static final String CODE_KEY_PREFIX = "sms:code:";
    private static final String RATE_LIMIT_KEY_PREFIX = "sms:rate:";
    private static final long CODE_TTL_MINUTES = 10;
    private static final long RATE_LIMIT_SECONDS = 60;
    private static final String MOCK_CODE = "1234";

    private final RedissonClient redissonClient;
    private final SmsSendDomainService smsSendDomainService;

    /** mock 模式（兼容配置 infinite.sms.mock=true 时不发送真实短信，开发零配置兜底） */
    private final boolean mockMode;

    public SmsCodeDomainService(
            RedissonClient redissonClient,
            SmsSendDomainService smsSendDomainService,
            SmsProperties smsProperties) {
        this.redissonClient = redissonClient;
        this.smsSendDomainService = smsSendDomainService;
        this.mockMode = smsProperties.isMockMode();
    }

    /**
     * 发送短信验证码
     *
     * @param mobile 手机号
     * @param scene 场景
     * @param clientIp 客户端 IP
     */
    public void sendSmsCode(String mobile, Integer scene, String clientIp) {
        // 1. 频率限制：同一手机号 60 秒内仅能发送一次
        String rateLimitKey = RATE_LIMIT_KEY_PREFIX + mobile;
        RLock lock = redissonClient.getLock(rateLimitKey + ":lock");
        try {
            if (!lock.tryLock(0, RATE_LIMIT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("发送过于频繁，请稍后重试");
            }

            RBucket<String> rateBucket = redissonClient.getBucket(rateLimitKey);
            if (rateBucket.isExists()) {
                throw new IllegalStateException("验证码已发送，请 60 秒后重试");
            }

            // 2. 生成验证码
            String code = mockMode ? MOCK_CODE : generateCode();

            // 3. 存储到 Redis（TTL 10 分钟）
            String codeKey = CODE_KEY_PREFIX + scene + ":" + mobile;
            RBucket<String> codeBucket = redissonClient.getBucket(codeKey);
            codeBucket.set(code, CODE_TTL_MINUTES, TimeUnit.MINUTES);

            // 4. 设置频率限制标记
            rateBucket.set("1", RATE_LIMIT_SECONDS, TimeUnit.SECONDS);

            // 5. 发送短信（模板编码化，参数日志脱敏）；失败时清理频控标记与验证码，允许立即重试
            if (!mockMode) {
                try {
                    smsSendDomainService.sendByCode(
                            SmsSceneEnum.sceneOf(scene).getTemplateCode(),
                            mobile,
                            java.util.Map.of("code", code),
                            true);
                } catch (Exception e) {
                    rateBucket.delete();
                    codeBucket.delete();
                    throw e;
                }
            }

            log.info(
                    "[sendSmsCode] mobile={}, scene={}, mock={}, code={}",
                    mobile,
                    scene,
                    mockMode,
                    mockMode ? MOCK_CODE : "***");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("发送短信验证码被中断", e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 校验并消费短信验证码（一次性）
     *
     * @param mobile 手机号
     * @param scene 场景
     * @param code 验证码
     * @return true=校验通过
     */
    public boolean useSmsCode(String mobile, Integer scene, String code) {
        String codeKey = CODE_KEY_PREFIX + scene + ":" + mobile;
        RBucket<String> bucket = redissonClient.getBucket(codeKey);
        String storedCode = bucket.getAndDelete();
        boolean ok = storedCode != null && storedCode.equals(code);
        log.info("[useSmsCode] mobile={}, scene={}, ok={}", mobile, scene, ok);
        return ok;
    }

    private String generateCode() {
        int code = (int) (Math.random() * 900000) + 100000;
        return String.valueOf(code);
    }
}
