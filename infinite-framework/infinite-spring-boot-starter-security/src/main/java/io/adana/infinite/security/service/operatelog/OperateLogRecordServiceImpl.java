package io.adana.infinite.security.service.operatelog;

import com.mzt.logapi.beans.LogRecord;
import com.mzt.logapi.service.ILogRecordService;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.system.logger.OperateLogCommonApi;
import io.adana.infinite.framework.common.system.logger.dto.OperateLogCreateReqDTO;
import io.adana.infinite.framework.common.utils.ServletUtil;
import io.adana.infinite.framework.common.utils.TraceUtils;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import io.vavr.control.Try;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;

/**
 * @author stanley
 * @version v1.0
 * @date 2026/02/26 11:32
 */
@Slf4j
public class OperateLogRecordServiceImpl implements ILogRecordService {

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            timeout = 5000,
            retries = 2,
            check = false)
    private OperateLogCommonApi operateLogApi;

    private static void fillUserFields(OperateLogCreateReqDTO reqDTO) {
        // 使用 SecurityFrameworkUtil。因为要考虑，rpc、mq、job，它其实不是 web；
        LoginUser loginUser = SecurityFrameworkUtil.getLoginUser();
        if (loginUser == null) {
            return;
        }
        reqDTO.setUserId(loginUser.getId());
        reqDTO.setUserType(loginUser.getUserType());
    }

    public static void fillModuleFields(OperateLogCreateReqDTO reqDTO, LogRecord logRecord) {
        reqDTO.setType(logRecord.getType());
        reqDTO.setSubType(logRecord.getSubType());
        reqDTO.setBizId(Long.parseLong(logRecord.getBizNo()));
        reqDTO.setAction(logRecord.getAction());
        reqDTO.setExtra(logRecord.getExtra());
    }

    private static void fillRequestFields(OperateLogCreateReqDTO reqDTO) {
        // 获得 Request 对象
        HttpServletRequest request = ServletUtil.getRequest();
        if (request == null) {
            return;
        }
        // 补全请求信息
        reqDTO.setRequestMethod(request.getMethod());
        reqDTO.setRequestUrl(request.getRequestURI());
        reqDTO.setUserIp(ServletUtil.getClientIP(request));
        reqDTO.setUserAgent(ServletUtil.getUserAgent(request));
    }

    @Override
    public void record(LogRecord logRecord) {
        OperateLogCreateReqDTO reqDTO = new OperateLogCreateReqDTO();
        Try.run(
                        () -> {
                            reqDTO.setTraceId(TraceUtils.getTraceId());
                            // 补充用户信息
                            fillUserFields(reqDTO);
                            // 补全模块信息
                            fillModuleFields(reqDTO, logRecord);
                            // 补全请求信息
                            fillRequestFields(reqDTO);

                            // 2. 异步记录日志
                            operateLogApi.createOperateLogAsync(reqDTO);
                        })
                .onFailure(
                        ex ->
                                log.error(
                                        "[record url:{}, log:{} exception]",
                                        reqDTO.getRequestUrl(),
                                        reqDTO,
                                        ex));
    }

    @Override
    public List<LogRecord> queryLog(String bizNo, String type) {
        throw new UnsupportedOperationException("使用 OperateLogApi 进行操作日志的查询");
    }

    @Override
    public List<LogRecord> queryLogByBizNo(String bizNo, String type, String subType) {
        throw new UnsupportedOperationException("使用 OperateLogApi 进行操作日志的查询");
    }
}
