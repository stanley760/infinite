package io.adana.infinite.framework.cache.config;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/17 00:03
 */
@Getter
@Setter
public class PenetrationProtectConfig {

    private boolean penetrationProtect;

    private Duration penetrationProtectTimeout;
}
