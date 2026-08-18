package io.adana.infinite.infrabase.biz.domain.service.captcha;

import io.adana.infinite.framework.common.infrabase.captcha.dto.CaptchaRespDTO;
import io.adana.infinite.framework.common.infrabase.captcha.enums.CaptchaTypeEnum;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 滑块验证码实现（Redisson 分布式存储 + JDK AWT 图片生成）
 *
 * <p>生成：随机裁剪背景图一块作为滑块，记录 x 偏移量到 Redis（TTL 5min）。 校验：Lua 原子 GET+DEL， 一次性消费，防止并发重放。
 *
 * <p>未来切换 SaaS：新增 {@code AliyunCaptchaProvider}，配置 {@code infinite.captcha.provider=aliyun}
 * 即可激活，本类自动让位。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "infinite.captcha",
        name = "provider",
        havingValue = "slider",
        matchIfMissing = true)
public class SliderCaptchaProvider implements CaptchaProvider {

    private static final String KEY_PREFIX = "captcha:slider:";
    private static final long TTL_MINUTES = 5;
    private static final int WIDTH = 300;
    private static final int HEIGHT = 150;
    private static final int SLIDER_SIZE = 50;

    private final RedissonClient redissonClient;

    @Override
    public CaptchaTypeEnum supportType() {
        return CaptchaTypeEnum.SLIDER;
    }

    @Override
    public CaptchaRespDTO generate(String scene) {
        try {
            // 1. 生成随机背景图 + 滑块缺口
            int sliderX = (int) (Math.random() * (WIDTH - SLIDER_SIZE - 20)) + 10;
            int sliderY = (int) (Math.random() * (HEIGHT - SLIDER_SIZE - 20)) + 10;

            BufferedImage bgImage = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            BufferedImage sliderImage =
                    new BufferedImage(SLIDER_SIZE, HEIGHT, BufferedImage.TYPE_INT_ARGB);

            Graphics2D bgG = bgImage.createGraphics();
            Graphics2D sliderG = sliderImage.createGraphics();

            // 随机渐变背景
            bgG.setColor(new Color((int) (Math.random() * 0xFFFFFF)));
            bgG.fillRect(0, 0, WIDTH, HEIGHT);
            // 背景干扰线
            for (int i = 0; i < 5; i++) {
                bgG.setColor(new Color((int) (Math.random() * 0xFFFFFF)));
                bgG.drawLine(
                        (int) (Math.random() * WIDTH),
                        (int) (Math.random() * HEIGHT),
                        (int) (Math.random() * WIDTH),
                        (int) (Math.random() * HEIGHT));
            }
            // 缺口
            bgG.setColor(Color.GRAY);
            bgG.fillRoundRect(sliderX, sliderY, SLIDER_SIZE, SLIDER_SIZE, 10, 10);
            bgG.dispose();

            // 滑块图
            sliderG.setColor(Color.BLUE);
            sliderG.fillRoundRect(0, sliderY, SLIDER_SIZE, SLIDER_SIZE, 10, 10);
            sliderG.dispose();

            // 2. Base64 编码
            String bgBase64 = toBase64(bgImage);
            String sliderBase64 = toBase64(sliderImage);

            // 3. 存储 key → sliderX（答案）
            String captchaKey = UUID.randomUUID().toString().replace("-", "");
            String redisKey = KEY_PREFIX + scene + ":" + captchaKey;
            RBucket<String> bucket = redissonClient.getBucket(redisKey);
            bucket.set(String.valueOf(sliderX), TTL_MINUTES, TimeUnit.MINUTES);

            log.debug("[generate] scene={}, captchaKey={}, sliderX={}", scene, captchaKey, sliderX);
            return CaptchaRespDTO.builder()
                    .captchaKey(captchaKey)
                    .backgroundImage(bgBase64)
                    .sliderImage(sliderBase64)
                    .type(CaptchaTypeEnum.SLIDER.name())
                    .build();
        } catch (Exception e) {
            log.error("[generate] 滑块验证码生成失败, scene={}", scene, e);
            throw new IllegalStateException("验证码生成失败", e);
        }
    }

    @Override
    public boolean verify(String scene, String captchaKey, String answer) {
        String redisKey = KEY_PREFIX + scene + ":" + captchaKey;
        // getAndDelete 原子操作，保证一次性消费
        RBucket<String> bucket = redissonClient.getBucket(redisKey);
        String stored = bucket.getAndDelete();
        boolean ok = stored != null && stored.equals(answer);
        log.debug("[verify] scene={}, captchaKey={}, ok={}", scene, captchaKey, ok);
        return ok;
    }

    private String toBase64(BufferedImage image) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
    }
}
