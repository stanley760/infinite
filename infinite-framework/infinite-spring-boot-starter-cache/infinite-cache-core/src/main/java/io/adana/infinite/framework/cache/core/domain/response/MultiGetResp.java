package io.adana.infinite.framework.cache.core.domain.response;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * @author stanley
 * @description:
 * @date 2025-05-22 10:32
 * @version 1.0
 */
public class MultiGetResp<K, V> extends CacheResp {
    private volatile Map<K, CacheGetResp<V>> values;

    public MultiGetResp(CompletionStage<DataResp> future) {
        super(future);
    }

    public MultiGetResp(CacheRespCode resultCode, String message, Map<K, CacheGetResp<V>> values) {
        super(CompletableFuture.completedFuture(new DataResp(resultCode, message, values)));
    }

    public MultiGetResp(Throwable e) {
        super(e);
    }

    public Map<K, CacheGetResp<V>> getValues() {
        waitForResult();
        return values;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void fetchResultSuccess(DataResp dataResp) {
        values = (Map<K, CacheGetResp<V>>) dataResp.getOriginData();
        super.fetchResultSuccess(dataResp);
    }

    @Override
    protected void fetchResultFail(Throwable e) {
        values = null;
        super.fetchResultFail(e);
    }

    public Map<K, V> unwrapValues() {
        waitForResult();
        if (values == null) {
            return null;
        }
        Map<K, V> m = new HashMap<>();
        values.forEach(
                (key, value) -> {
                    if (value.isSuccess()) {
                        m.put(key, value.getValue());
                    }
                });
        return m;
    }
}
