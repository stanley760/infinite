package io.adana.infinite.framework.web.service.strategy;

/**
 * @author sakura
 */
public interface StrategyBizHandleService<T, S> {

    /**
     * 处理业务逻辑
     *
     * @param t 业务参数
     * @return 处理结果
     */
    S deal(T t) throws Exception;
}
