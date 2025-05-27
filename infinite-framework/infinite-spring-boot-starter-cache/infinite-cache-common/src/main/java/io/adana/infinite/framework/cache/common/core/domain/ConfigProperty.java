package io.adana.infinite.framework.cache.common.core.domain;

import lombok.Getter;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.util.Assert;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author stanley
 * @description: parse some config properties from
 *  the spring class named ConfigurableEnvironment
 * @datetime 2025-05-14 14:44
 * @version: 1.0
 */
public class ConfigProperty {

    private final ConfigurableEnvironment environment;
    @Getter
    private final String prefix;

    /**
     * 创建配置树
     *
     * @param environment 环境配置
     * @param prefix 前缀
     */
    public ConfigProperty(ConfigurableEnvironment environment, String prefix) {
        Assert.notNull(environment, "environment 不能为 null");
        Assert.notNull(prefix, "prefix 不能为 null");
        this.environment = environment;
        this.prefix = prefix;
    }

    /**
     * 创建子树
     *
     * @param prefix 子树前缀
     * @return 子配置树
     */
    public ConfigProperty subTree(String prefix) {
        return new ConfigProperty(environment, fullPrefixOrKey(prefix));
    }

    /**
     * 获取完整的前缀或键
     *
     * @param prefixOrKey 前缀或键
     * @return 完整的前缀或键
     */
    private String fullPrefixOrKey(String prefixOrKey) {
        return this.prefix + prefixOrKey;
    }

    /**
     * 获取所有匹配前缀的属性
     *
     * @return 属性映射
     */
    public Map<String, Object> getProperties() {
        Map<String, Object> properties = new HashMap<>();

        for (PropertySource<?> source : environment.getPropertySources()) {
            if (source instanceof EnumerablePropertySource<?> enumSource) {

                for (String name : enumSource.getPropertyNames()) {
                    if (name != null && name.startsWith(prefix)) {
                        String subKey = name.substring(prefix.length());
                        properties.put(subKey, environment.getProperty(name));
                    }
                }
            }
        }

        return Collections.unmodifiableMap(properties);
    }

    /**
     * 检查是否包含指定键的属性
     *
     * @param key 键
     * @return 是否包含
     */
    public boolean containsProperty(String key) {
        return environment.containsProperty(fullPrefixOrKey(key));
    }

    /**
     * 获取属性值
     *
     * @param key 键
     * @return 属性值
     */
    public String getProperty(String key) {
        return environment.getProperty(fullPrefixOrKey(key));
    }

    /**
     * 获取属性值，如果不存在则返回默认值
     *
     * @param key 键
     * @param defaultValue 默认值
     * @return 属性值或默认值
     */
    public String getProperty(String key, String defaultValue) {
        return getOptionalProperty(key).orElse(defaultValue);
    }

    /**
     * 获取布尔属性值，如果不存在则返回默认值
     *
     * @param key 键
     * @param defaultValue 默认值
     * @return 布尔属性值或默认值
     */
    public boolean getProperty(String key, boolean defaultValue) {
        return getOptionalProperty(key, Boolean::parseBoolean).orElse(defaultValue);
    }

    /**
     * 获取整数属性值，如果不存在则返回默认值
     *
     * @param key 键
     * @param defaultValue 默认值
     * @return 整数属性值或默认值
     */
    public int getProperty(String key, int defaultValue) {
        return getOptionalProperty(key, Integer::parseInt).orElse(defaultValue);
    }

    /**
     * 获取长整数属性值，如果不存在则返回默认值
     *
     * @param key 键
     * @param defaultValue 默认值
     * @return 长整数属性值或默认值
     */
    public long getProperty(String key, long defaultValue) {
        return getOptionalProperty(key, Long::parseLong).orElse(defaultValue);
    }

    /**
     * 获取可选的属性值
     *
     * @param key 键
     * @return 可选的属性值
     */
    public Optional<String> getOptionalProperty(String key) {
        return Optional.ofNullable(getProperty(key));
    }

    /**
     * 获取可选的转换后的属性值
     *
     * @param key 键
     * @param converter 转换器
     * @param <T> 目标类型
     * @return 可选的转换后的属性值
     */
    public <T> Optional<T> getOptionalProperty(String key, Function<String, T> converter) {
        return getOptionalProperty(key).map(converter);
    }


    /**
     * 获取直接子键集合
     *
     * @return 直接子键集合
     */
    public Set<String> directChildrenKeys() {
        return getProperties().keySet().stream()
                .map(s -> {
                    int dotIndex = s.indexOf('.');
                    return dotIndex >= 0 ? s.substring(0, dotIndex) : null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /**
     * 获取所有子树
     *
     * @return 子树映射
     */
    public Map<String, ConfigProperty> getSubTrees() {
        return directChildrenKeys().stream()
                .collect(Collectors.toMap(
                        key -> key,
                        key -> subTree(key + ".")
                ));
    }

    /**
     * 获取指定类型的属性值
     *
     * @param key 键
     * @param targetType 目标类型
     * @param <T> 目标类型
     * @return 属性值
     */
    public <T> T getProperty(String key, Class<T> targetType) {
        return environment.getProperty(fullPrefixOrKey(key), targetType);
    }

    /**
     * 获取指定类型的属性值，如果不存在则返回默认值
     *
     * @param key 键
     * @param targetType 目标类型
     * @param defaultValue 默认值
     * @param <T> 目标类型
     * @return 属性值或默认值
     */
    public <T> T getProperty(String key, Class<T> targetType, T defaultValue) {
        T value = getProperty(key, targetType);
        return value != null ? value : defaultValue;
    }

    @Override
    public String toString() {
        return "ConfigProperty{prefix='" + prefix + "'}";
    }
}

