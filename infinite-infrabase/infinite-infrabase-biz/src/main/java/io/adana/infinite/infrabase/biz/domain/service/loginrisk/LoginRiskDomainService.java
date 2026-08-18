package io.adana.infinite.infrabase.biz.domain.service.loginrisk;

import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 登录风控领域服务
 *
 * <p>基于 Redisson（Redis）实现分布式登录失败计数与账号/IP 锁定，天然支持多实例。
 *
 * <ul>
 *   <li>用户名维度：失败 ≥ {@code maxFailCount} 次锁定 {@code lockMinutes} 分钟
 *   <li>IP 维度：失败 ≥ {@code maxIpFailCount} 次拉黑 {@code ipLockMinutes} 分钟
 * </ul>
 *
 * @author stanley
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoginRiskDomainService {

    private static final String KEY_USER_FAIL = "login:risk:user:fail:";
    private static final String KEY_USER_LOCK = "login:risk:user:lock:";
    private static final String KEY_IP_FAIL = "login:risk:ip:fail:";
    private static final String KEY_IP_LOCK = "login:risk:ip:lock:";

    private final RedissonClient redissonClient;

    @Value("${infinite.login-risk.max-fail-count:5}")
    private int maxFailCount;

    @Value("${infinite.login-risk.lock-minutes:30}")
    private int lockMinutes;

    @Value("${infinite.login-risk.max-ip-fail-count:20}")
    private int maxIpFailCount;

    @Value("${infinite.login-risk.ip-lock-minutes:60}")
    private int ipLockMinutes;

    /**
     * 检查登录风险
     *
     * @return null=允许登录；非空=锁定原因
     */
    public String checkRisk(String username, String clientIp) {
        // 检查账号锁定
        RBucket<String> userLock = redissonClient.getBucket(KEY_USER_LOCK + username);
        if (userLock.isExists()) {
            return "账号已被锁定，请 " + lockMinutes + " 分钟后重试";
        }
        // 检查 IP 拉黑
        RBucket<String> ipLock = redissonClient.getBucket(KEY_IP_LOCK + clientIp);
        if (ipLock.isExists()) {
            return "IP 已被限制登录，请稍后重试";
        }
        return null;
    }

    /**
     * 记录登录结果
     *
     * <p>成功：清零失败计数；失败：计数 +1，达阈值自动锁定。
     */
    public void recordResult(String username, String clientIp, boolean success) {
        if (success) {
            redissonClient.getAtomicLong(KEY_USER_FAIL + username).delete();
            redissonClient.getAtomicLong(KEY_IP_FAIL + clientIp).delete();
            log.debug("[recordResult] 登录成功, 清零计数, username={}", username);
            return;
        }

        // 用户名失败计数
        RAtomicLong userFail = redissonClient.getAtomicLong(KEY_USER_FAIL + username);
        long userFailCount = userFail.incrementAndGet();
        userFail.expire(lockMinutes, TimeUnit.MINUTES);
        if (userFailCount >= maxFailCount) {
            redissonClient
                    .getBucket(KEY_USER_LOCK + username)
                    .set("1", lockMinutes, TimeUnit.MINUTES);
            log.warn("[recordResult] 账号锁定, username={}, failCount={}", username, userFailCount);
        }

        // IP 失败计数
        RAtomicLong ipFail = redissonClient.getAtomicLong(KEY_IP_FAIL + clientIp);
        long ipFailCount = ipFail.incrementAndGet();
        ipFail.expire(ipLockMinutes, TimeUnit.MINUTES);
        if (ipFailCount >= maxIpFailCount) {
            redissonClient
                    .getBucket(KEY_IP_LOCK + clientIp)
                    .set("1", ipLockMinutes, TimeUnit.MINUTES);
            log.warn("[recordResult] IP 拉黑, ip={}, failCount={}", clientIp, ipFailCount);
        }
    }
}
