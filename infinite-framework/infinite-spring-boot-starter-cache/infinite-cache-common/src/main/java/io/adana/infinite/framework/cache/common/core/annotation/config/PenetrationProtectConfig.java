package io.adana.infinite.framework.cache.common.core.annotation.config;

import lombok.Getter;
import lombok.Setter;

import java.time.Duration;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/17 00:03
 **/
@Getter
@Setter
public class PenetrationProtectConfig {

    private boolean penetrationProtect;

    private Duration penetrationProtectTimeout;
}
