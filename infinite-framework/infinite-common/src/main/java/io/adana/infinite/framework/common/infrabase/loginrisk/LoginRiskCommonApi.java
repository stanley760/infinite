package io.adana.infinite.framework.common.infrabase.loginrisk;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.infrabase.loginrisk.dto.LoginRiskCheckReqDTO;
import io.adana.infinite.framework.common.infrabase.loginrisk.dto.LoginRiskRecordReqDTO;
import jakarta.validation.Valid;

/**
 * 登录风控跨服务 RPC 接口
 *
 * <p>由 {@code infinite-infrabase-biz} 提供 Dubbo 实现。封装登录失败计数、账号锁定、IP 黑名单等风控能力。 基于
 * Redis（Redisson）实现，天然支持分布式多实例。
 *
 * @author stanley
 */
public interface LoginRiskCommonApi {

    /**
     * 检查登录风险（登录前调用）
     *
     * <p>检查账号是否被锁定、IP 是否被拉黑。
     *
     * @param reqDTO 风控检查请求（username + ip）
     * @return success=允许登录；fail=被锁定/拉黑（msg 含原因）
     */
    BaseResponse<Boolean> checkLoginRisk(@Valid LoginRiskCheckReqDTO reqDTO);

    /**
     * 记录登录结果（登录后调用）
     *
     * <p>成功：清零失败计数；失败：失败计数 +1，达到阈值自动锁定。
     *
     * @param reqDTO 登录结果记录（username + ip + success）
     * @return success=记录成功
     */
    BaseResponse<Boolean> recordLoginResult(@Valid LoginRiskRecordReqDTO reqDTO);
}
