package io.adana.infinite.framework.cache.core.browser;

import io.adana.infinite.framework.cache.core.support.Cache;

/**
 * 缓存 key 只读浏览 SPI。
 *
 * <p>各客户端模块（jedis/lettuce/redisson/springdata）及本地缓存分别提供实现， 由管理端按 {@link #supports(Cache)} 分发。
 *
 * <p>实现约束：
 *
 * <ul>
 *   <li>只允许 SCAN 类增量遍历，禁止 KEYS 全量命令
 *   <li>单页条数强制上限 {@link #MAX_LIMIT}
 *   <li>browse 的 pattern 为实例 keyPrefix 之后的匹配段，实现负责拼接前缀， 防止越权浏览其他应用的 key 空间
 *   <li>所有方法只读，不得修改缓存内容
 * </ul>
 *
 * @author stanley
 */
public interface CacheKeyBrowser<K, V> {

    /** 单页最大条数 */
    int MAX_LIMIT = 500;

    /** 值预览最大字节数（超出截断） */
    int MAX_PREVIEW_BYTES = 64 * 1024;

    /** 是否支持该缓存实例（按 unwrap 后的底层类型判断） */
    boolean supports(Cache<K, V> cache);

    /**
     * cursor 分页浏览 key。
     *
     * @param cache 缓存实例
     * @param pattern keyPrefix 之后的匹配段，null/空表示前缀下全量；支持 * 通配
     * @param cursor 上一页返回的游标，null 表示首页
     * @param limit 期望条数，实现强制截断到 {@link #MAX_LIMIT}
     */
    KeyPageResult browse(Cache<K, V> cache, String pattern, String cursor, int limit);

    /**
     * 值预览：读取并解码为 JSON 展示，超过 {@link #MAX_PREVIEW_BYTES} 截断。
     *
     * @param key browse 返回的完整 key（含前缀）
     */
    KeyValuePreview preview(Cache<K, V> cache, String key);
}
