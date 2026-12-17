package io.adana.infinite.framework.cache.core.browser;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * key 浏览分页结果。
 *
 * @author stanley
 */
@Getter
@Setter
public class KeyPageResult implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    private List<KeyItem> keys;

    /** 下一页游标，null 表示没有更多 */
    private String nextCursor;

    private boolean hasMore;

    public static KeyPageResult of(List<KeyItem> keys, String nextCursor, boolean hasMore) {
        KeyPageResult result = new KeyPageResult();
        result.setKeys(keys);
        result.setNextCursor(nextCursor);
        result.setHasMore(hasMore);
        return result;
    }

    public static KeyPageResult empty() {
        return of(List.of(), null, false);
    }

    /** 单个 key 的元信息 */
    @Getter
    @Setter
    public static class KeyItem implements Serializable {

        @Serial private static final long serialVersionUID = 1L;

        /** 完整 key（含实例前缀） */
        private String key;

        /** 剩余过期时间毫秒；-1 永不过期；null 未知 */
        private Long ttlMillis;

        /** 值大小（字节）；null 未知 */
        private Long sizeBytes;

        public static KeyItem of(String key, Long ttlMillis, Long sizeBytes) {
            KeyItem item = new KeyItem();
            item.setKey(key);
            item.setTtlMillis(ttlMillis);
            item.setSizeBytes(sizeBytes);
            return item;
        }
    }
}
