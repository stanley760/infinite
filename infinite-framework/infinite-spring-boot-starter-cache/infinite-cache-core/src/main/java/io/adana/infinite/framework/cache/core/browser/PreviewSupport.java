package io.adana.infinite.framework.cache.core.browser;

import com.alibaba.fastjson2.JSON;
import io.adana.infinite.framework.cache.core.domain.response.CacheValueHolder;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;

/**
 * 值预览公共逻辑：解码 → JSON 渲染 → 截断。所有浏览器实现共用。
 *
 * @author stanley
 */
@Slf4j
public final class PreviewSupport {

    private PreviewSupport() {}

    /**
     * 渲染远程缓存的原始字节值。
     *
     * @param key 完整 key
     * @param data 原始字节（null 表示不存在）
     * @param valueDecoder 实例配置的值解码器
     * @param ttlMillis 剩余过期毫秒（null 未知）
     */
    public static KeyValuePreview render(
            String key, byte[] data, Function<byte[], Object> valueDecoder, Long ttlMillis) {
        if (data == null) {
            return KeyValuePreview.notExists(key);
        }
        Object holderObj;
        try {
            holderObj = valueDecoder.apply(data);
        } catch (Throwable e) {
            log.debug("preview decode fail, key={}", key, e);
            return KeyValuePreview.notPreviewable(key, "值解码失败（序列化格式不匹配或数据损坏）", (long) data.length);
        }
        Object value =
                holderObj instanceof CacheValueHolder<?> holder ? holder.getValue() : holderObj;
        KeyValuePreview preview = renderValue(key, value, ttlMillis);
        preview.setSizeBytes((long) data.length);
        return preview;
    }

    /** 渲染已解码的对象值（本地缓存直接使用） */
    public static KeyValuePreview renderValue(String key, Object value, Long ttlMillis) {
        KeyValuePreview preview = new KeyValuePreview();
        preview.setKey(key);
        preview.setExists(true);
        preview.setTtlMillis(ttlMillis);
        String json;
        try {
            json = JSON.toJSONString(value);
        } catch (Throwable e) {
            log.debug("preview json render fail, key={}", key, e);
            preview.setPreviewable(false);
            preview.setMessage("值无法渲染为 JSON：" + e.getClass().getSimpleName());
            return preview;
        }
        preview.setPreviewable(true);
        if (json != null
                && json.getBytes(StandardCharsets.UTF_8).length
                        > CacheKeyBrowser.MAX_PREVIEW_BYTES) {
            // 按字符截断后再标记，避免截断出非法 JSON 也无妨——前端按纯文本展示
            int maxChars = Math.min(json.length(), CacheKeyBrowser.MAX_PREVIEW_BYTES);
            preview.setValueJson(json.substring(0, maxChars));
            preview.setTruncated(true);
            preview.setMessage("值过大，已截断展示");
        } else {
            preview.setValueJson(json);
        }
        return preview;
    }
}
