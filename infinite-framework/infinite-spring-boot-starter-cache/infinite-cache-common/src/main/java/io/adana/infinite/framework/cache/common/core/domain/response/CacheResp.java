package io.adana.infinite.framework.cache.common.core.domain.response;

import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import lombok.Setter;
import java.time.Duration;
import java.util.concurrent.*;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-22 10:12
 * @version: 1.0
 */
public class CacheResp {
    public static final String MSG_ILLEGAL_ARGUMENT = "illegal argument";

    private static Duration DEFAULT_TIMEOUT = CacheConstant.ASYNC_RESULT_TIMEOUT;

    // 常用结果对象，避免重复创建
    public static final CacheResp SUCCESS_WITHOUT_MSG = new CacheResp(CacheRespCode.SUCCESS, null);
    public static final CacheResp PART_SUCCESS_WITHOUT_MSG = new CacheResp(CacheRespCode.PART_SUCCESS, null);
    public static final CacheResp FAIL_WITHOUT_MSG = new CacheResp(CacheRespCode.FAIL, null);
    public static final CacheResp FAIL_ILLEGAL_ARGUMENT = new CacheResp(CacheRespCode.FAIL, MSG_ILLEGAL_ARGUMENT);
    public static final CacheResp EXISTS_WITHOUT_MSG = new CacheResp(CacheRespCode.EXISTS, null);

    private volatile CacheRespCode resultCode;
    private volatile String message;
    private final CompletionStage<DataResp> future;

    @Setter
    private volatile Duration timeout = DEFAULT_TIMEOUT;

    public CacheResp(CompletionStage<DataResp> future) {
        this.future = future;
    }

    public CacheResp(CacheRespCode resultCode, String message) {
        this(CompletableFuture.completedFuture(new DataResp(resultCode, message, null)));
    }

    public CacheResp(Throwable ex) {
        future = CompletableFuture.completedFuture(new DataResp(ex));
    }

    public boolean isSuccess() {
        return getResultCode() == CacheRespCode.SUCCESS;
    }

    public void waitForResult() {
        waitForResult(timeout);
    }

    public void waitForResult(Duration timeout) {
        if (resultCode != null) {
            return;
        }
        try {
            DataResp dataResp = future.toCompletableFuture().get(
                    timeout.toMillis(), TimeUnit.MILLISECONDS);
            fetchResultSuccess(dataResp);
        } catch (TimeoutException | InterruptedException | ExecutionException e) {
            fetchResultFail(e);
        }
    }

    protected void fetchResultSuccess(DataResp dataResp) {
        message = dataResp.getMessage();
        resultCode = dataResp.getResultCode();
    }

    protected void fetchResultFail(Throwable e) {
        message = e.getClass() + ":" + e.getMessage();
        resultCode = CacheRespCode.FAIL;
    }

    public CacheRespCode getResultCode() {
        waitForResult();
        return resultCode;
    }

    public String getMessage() {
        waitForResult();
        return message;
    }

    public CompletionStage<DataResp> future() {
        return future;
    }

    public static void setDefaultTimeout(Duration defaultTimeout) {
        DEFAULT_TIMEOUT = defaultTimeout;
    }

}
