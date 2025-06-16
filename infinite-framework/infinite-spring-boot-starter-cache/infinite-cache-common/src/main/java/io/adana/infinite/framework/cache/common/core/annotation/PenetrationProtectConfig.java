package io.adana.infinite.framework.cache.common.core.annotation;

import java.time.Duration;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/17 00:03
 **/
public class PenetrationProtectConfig {

    private boolean penetrationProtect;
    private Duration penetrationProtectTimeout;

    public boolean isPenetrationProtect() {
        return penetrationProtect;
    }

    public void setPenetrationProtect(boolean penetrationProtect) {
        this.penetrationProtect = penetrationProtect;
    }

    public Duration getPenetrationProtectTimeout() {
        return penetrationProtectTimeout;
    }

    public void setPenetrationProtectTimeout(Duration penetrationProtectTimeout) {
        this.penetrationProtectTimeout = penetrationProtectTimeout;
    }
}
