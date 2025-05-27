package io.adana.infinite.framework.cache.common.core.domain.enums;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-20 16:13
 * @version: 1.0
 */
@Getter
@Setter
@NoArgsConstructor
public class RefreshPolicy implements Cloneable {

    private Long refreshTime;

    private Long expireRefreshAfterLastAccess;

    private Long refreshLockTimeout = 60 * 1000L;

    public static RefreshPolicy newPolicy(long time, TimeUnit timeUnit) {
        RefreshPolicy p = new RefreshPolicy();
        p.refreshTime = timeUnit.toMillis(time);
        return p;
    }

    public RefreshPolicy expireRefreshAfterLastAccess(long time, TimeUnit timeUnit) {
        this.expireRefreshAfterLastAccess = timeUnit.toMillis(time);
        return this;
    }

    public RefreshPolicy refreshLockTimeout(long time, TimeUnit timeUnit) {
        this.refreshLockTimeout = timeUnit.toMillis(time);
        return this;
    }

    @Override
    public RefreshPolicy clone() {
        try {
            return (RefreshPolicy) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException(e);
        }
    }
}
