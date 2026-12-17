package io.adana.infinite.framework.cache.core.browser;

import java.io.Serial;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;

/**
 * 缓存值预览结果（只读）。
 *
 * @author stanley
 */
@Getter
@Setter
public class KeyValuePreview implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    private String key;

    private boolean exists;

    /** 是否可预览为文本；JAVA/KRYO 等二进制序列化不可预览 */
    private boolean previewable;

    /** JSON 文本（可能截断）；不可预览时为 null */
    private String valueJson;

    /** 不可预览/截断等说明信息 */
    private String message;

    /** 是否被截断 */
    private boolean truncated;

    /** 剩余过期时间毫秒；-1 永不过期；null 未知 */
    private Long ttlMillis;

    /** 值大小（字节）；null 未知 */
    private Long sizeBytes;

    public static KeyValuePreview notExists(String key) {
        KeyValuePreview preview = new KeyValuePreview();
        preview.setKey(key);
        preview.setExists(false);
        return preview;
    }

    public static KeyValuePreview notPreviewable(String key, String message, Long sizeBytes) {
        KeyValuePreview preview = new KeyValuePreview();
        preview.setKey(key);
        preview.setExists(true);
        preview.setPreviewable(false);
        preview.setMessage(message);
        preview.setSizeBytes(sizeBytes);
        return preview;
    }
}
