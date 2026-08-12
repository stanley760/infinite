package io.adana.infinite.dtp.notifier;

import io.adana.infinite.dtp.config.NotifyPlatform;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 通知器工厂，按平台标识分发到对应 {@link Notifier}。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class NotifierFactory {

    private final Map<String, Notifier> notifierMap = new HashMap<>();

    public NotifierFactory(List<Notifier> notifiers) {
        if (notifiers != null) {
            for (Notifier notifier : notifiers) {
                notifierMap.put(notifier.platform(), notifier);
            }
        }
    }

    /**
     * 根据平台配置获取通知器。
     *
     * @param platform 平台配置
     * @return 通知器，无匹配返回 null
     */
    public Notifier getNotifier(NotifyPlatform platform) {
        if (platform == null || platform.getPlatform() == null) {
            return null;
        }
        return notifierMap.get(platform.getPlatform());
    }
}
