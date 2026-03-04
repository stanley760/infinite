package io.adana.infinite.framework.cache.common.core.domain.response;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * @author ywb
 * @description:
 * @datetime 2025-05-22 10:23
 * @version: 1.0
 */
public class CacheGetResp<V> extends CacheResp {
    private volatile V value;
    private volatile CacheValueHolder<V> holder;

    // 常用结果对象，避免重复创建
    public static final CacheGetResp<?> NOT_EXISTS_WITHOUT_MSG = new CacheGetResp<>(CacheRespCode.NOT_EXISTS, null, null);
    public static final CacheGetResp<?> EXPIRED_WITHOUT_MSG = new CacheGetResp<>(CacheRespCode.EXPIRED, null, null);

    /**
     * 获取"不存在"响应的泛型实例，避免类型转换
     */
    @SuppressWarnings("unchecked")
    public static <V> CacheGetResp<V> notExists() {
        return (CacheGetResp<V>) NOT_EXISTS_WITHOUT_MSG;
    }

    /**
     * 获取"已过期"响应的泛型实例，避免类型转换
     */
    @SuppressWarnings("unchecked")
    public static <V> CacheGetResp<V> expired() {
        return (CacheGetResp<V>) EXPIRED_WITHOUT_MSG;
    }

    public CacheGetResp(CacheRespCode resultCode, String message, CacheValueHolder<V> holder) {
        super(CompletableFuture.completedFuture(new DataResp(resultCode, message, holder)));
    }

    public CacheGetResp(CompletionStage<DataResp> future) {
        super(future);
    }

    public CacheGetResp(Throwable ex) {
        super(ex);
    }

    public V getValue() {
        waitForResult();
        return value;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void fetchResultSuccess(DataResp dataResp) {
        holder = (CacheValueHolder<V>) dataResp.getOriginData();
        value = (V) unwrapValue(holder);
        super.fetchResultSuccess(dataResp);
    }

    static Object unwrapValue(Object holder) {
        Object v = holder;
        while (v instanceof CacheValueHolder) {
            v = ((CacheValueHolder<?>) v).getValue();
        }
        return v;
    }

    @Override
    protected void fetchResultFail(Throwable e) {
        value = null;
        super.fetchResultFail(e);
    }

    public CacheValueHolder<V> getHolder() {
        waitForResult();
        return holder;
    }
}
