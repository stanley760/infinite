package io.adana.infinite.framework.web.utils;

import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @version 1.0
 * @description get the environment information
 * @date 2026-06-11 10:05
 */
@Component
public class SpringEnvUtil implements EnvironmentAware {

    // 静态变量保存 Environment 实例
    private static Environment environment;

    @Override
    public void setEnvironment(Environment env) {
        SpringEnvUtil.environment = env;
    }

    /**
     * 获取当前激活的 Profile
     * @return 激活的 profile 字符串，如果没有配置则返回 "default"
     */
    public static String getActiveProfile() {
        if (environment == null) {
            throw new IllegalStateException("Spring Environment 尚未初始化，请确保该类被 Spring 扫描并实例化。");
        }
        String[] profiles = environment.getActiveProfiles();
        return profiles.length > 0 ? profiles[0] : "default";
    }

    /**
     * (可选) 判断当前是否是指定的 profile
     */
    public static boolean isProfile(String profileName) {
        if (environment == null) {
            return false;
        }
        return environment.acceptsProfiles(org.springframework.core.env.Profiles.of(profileName));
    }
}
