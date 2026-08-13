package io.adana.infinite.framework.job.xxl;

import com.google.common.hash.Hashing;
import com.xxl.job.core.constant.ExecutorBlockStrategyEnum;
import com.xxl.job.core.glue.GlueTypeEnum;
import com.xxl.job.core.openapi.ExecutorBiz;
import com.xxl.job.core.openapi.model.TriggerRequest;
import com.xxl.tool.http.HttpTool;
import com.xxl.tool.response.Response;
import io.adana.infinite.framework.common.controller.InfiniteCommonController;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.CommonUtil;
import io.adana.infinite.framework.common.utils.IpUtil;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author ywb
 * @date 2025-03-04 17:36
 * @version 1.0
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/xxlJob")
@Tag(name = "xxlJob", description = "xxlJob接口管理-api")
public class XxlJobController extends InfiniteCommonController<Void> {

    private final XxlJobProperties xxlJobProperty;

    @GetMapping("/handle/{name}/{params}")
    public BaseResponse<Void> handleExcetor(
            @PathVariable("name") String name, @PathVariable("params") String params) {
        String adminClientAddressUrl = "http://" + IpUtil.getIp() + ":" + xxlJobProperty.getPort();
        String accessToken = xxlJobProperty.getAccessToken();
        ExecutorBiz executorBiz =
                HttpTool.createClient()
                        .url(adminClientAddressUrl)
                        .header("XXL-JOB-ACCESS-TOKEN", accessToken)
                        .proxy(ExecutorBiz.class);
        Response<String> retval = executorBiz.run(getTriggerRequest(name, params));
        log.info("retval:{}", JacksonUtil.toJsonString(retval));
        // 200 表示正常、其他失败
        if (retval.isSuccess()) {
            return success();
        }
        return error(retval.getMsg());
    }

    private TriggerRequest getTriggerRequest(String name, String params) {
        TriggerRequest triggerRequest = new TriggerRequest();
        String uuid = CommonUtil.getUuid();
        int id = Hashing.murmur3_32_fixed().hashString(uuid, StandardCharsets.UTF_8).asInt();
        // 任务ID
        triggerRequest.setJobId(id);
        // 任务标识
        triggerRequest.setExecutorHandler(name);
        // 任务参数
        triggerRequest.setExecutorParams(params);
        // 任务阻塞策略，可选值参考 com.xxl.job.core.constant.ExecutorBlockStrategyEnum
        triggerRequest.setExecutorBlockStrategy(ExecutorBlockStrategyEnum.COVER_EARLY.name());
        // 任务模式，可选值参考 com.xxl.job.core.glue.GlueTypeEnum
        triggerRequest.setGlueType(GlueTypeEnum.BEAN.name());
        // GLUE脚本代码
        triggerRequest.setGlueSource(null);
        // GLUE脚本更新时间，用于判定脚本是否变更以及是否需要刷新
        triggerRequest.setGlueUpdatetime(System.currentTimeMillis());
        // 本次调度日志ID
        triggerRequest.setLogId(triggerRequest.getJobId());
        // 本次调度日志时间
        triggerRequest.setLogDateTime(System.currentTimeMillis());
        return triggerRequest;
    }
}
