package io.adana.infinite.security.service.security;

import static io.adana.infinite.framework.common.utils.CacheUtils.buildCache;
import static io.adana.infinite.security.util.SecurityFrameworkUtil.getLoginUserId;
import static io.adana.infinite.security.util.SecurityFrameworkUtil.skipPermissionCheck;

import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.adana.infinite.framework.common.interfaces.KeyValue;
import io.adana.infinite.framework.common.system.permission.PermissionCommonApi;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import org.apache.commons.collections4.CollectionUtils;

/**
 * 默认的 {@link SecurityFrameworkService} 实现类
 *
 * @author 芋道源码
 */
@AllArgsConstructor
public class SecurityFrameworkServiceImpl implements SecurityFrameworkService {

    private final PermissionCommonApi permissionApi;

    /** 针对 {@link #hasAnyRoles(String...)} 的缓存 */
    private final LoadingCache<KeyValue<Long, List<String>>, Boolean> hasAnyRolesCache =
            buildCache(
                    Duration.ofMinutes(1L),
                    new CacheLoader<>() {
                        @Override
                        public Boolean load(KeyValue<Long, List<String>> key) {
                            return permissionApi
                                    .hasAnyRoles(
                                            key.getKey(), key.getValue().toArray(new String[0]))
                                    .getData();
                        }
                    });

    /** 针对 {@link #hasAnyPermissions(String...)} 的缓存 */
    private final LoadingCache<KeyValue<Long, List<String>>, Boolean> hasAnyPermissionsCache =
            buildCache(
                    Duration.ofMinutes(1L),
                    new CacheLoader<>() {
                        @Override
                        public Boolean load(KeyValue<Long, List<String>> key) {
                            return permissionApi
                                    .hasAnyPermissions(
                                            key.getKey(), key.getValue().toArray(new String[0]))
                                    .getData();
                        }
                    });

    @Override
    public boolean hasPermission(String permission) {
        return hasAnyPermissions(permission);
    }

    @Override
    @SneakyThrows
    public boolean hasAnyPermissions(String... permissions) {
        // 特殊：跨租户访问
        if (skipPermissionCheck()) {
            return true;
        }

        // 权限校验
        Long userId = getLoginUserId();
        if (userId == null) {
            return false;
        }
        return hasAnyPermissionsCache.get(new KeyValue<>(userId, Arrays.asList(permissions)));
    }

    @Override
    public boolean hasRole(String role) {
        return hasAnyRoles(role);
    }

    @Override
    @SneakyThrows
    public boolean hasAnyRoles(String... roles) {
        // 特殊：跨租户访问
        if (skipPermissionCheck()) {
            return true;
        }

        // 权限校验
        Long userId = getLoginUserId();
        if (userId == null) {
            return false;
        }
        return hasAnyRolesCache.get(new KeyValue<>(userId, Arrays.asList(roles)));
    }

    @Override
    public boolean hasScope(String scope) {
        return hasAnyScopes(scope);
    }

    @Override
    public boolean hasAnyScopes(String... scope) {
        // 特殊：跨租户访问
        if (skipPermissionCheck()) {
            return true;
        }

        // 权限校验
        LoginUser user = SecurityFrameworkUtil.getLoginUser();
        if (user == null) {
            return false;
        }
        return CollectionUtils.containsAny(user.getScopes(), Arrays.asList(scope));
    }
}
