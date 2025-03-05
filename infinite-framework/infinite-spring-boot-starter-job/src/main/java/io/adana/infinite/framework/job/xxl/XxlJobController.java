package io.adana.infinite.framework.job.xxl;

import com.alibaba.fastjson.JSON;
import com.google.common.hash.Hashing;
import com.xxl.job.core.biz.ExecutorBiz;
import com.xxl.job.core.biz.client.ExecutorBizClient;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.biz.model.TriggerParam;
import com.xxl.job.core.enums.ExecutorBlockStrategyEnum;
import com.xxl.job.core.glue.GlueTypeEnum;
import io.adana.infinite.framework.common.controller.InfiniteCommonController;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.CommonUtil;
import io.adana.infinite.framework.common.utils.IpUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/**
 * @author ywb
 * @description:
 * @datetime 2025-03-04 17:36
 * @version: 1.0
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/xxlJob")
@Tag(name = "xxlJob", description = "xxlJob接口管理-api")
public class XxlJobController extends InfiniteCommonController<Void> {

    private final XxlJobProperties xxlJobProperty;


    @GetMapping("/handle/{name}/{params}")
    public BaseResponse<Void> handleExcetor(@PathVariable("name") String name,@PathVariable("params") String params) {
        String adminClientAddressUrl = "http://"+ IpUtil.getIp() + ":" + xxlJobProperty.getPort();
        String accessToken = xxlJobProperty.getAccessToken();
        ExecutorBiz executorBiz = new ExecutorBizClient(adminClientAddressUrl, accessToken);
        ReturnT<String> retval = executorBiz.run(getTriggerParam(name, params));
        log.info("retval:{}", JSON.toJSONString(retval));
        // 200 表示正常、其他失败
        if(retval.getCode() == 200){
           return success();
        }
        return error(retval.getMsg());
    }


    private TriggerParam getTriggerParam(String name, String params){
        TriggerParam triggerParam = new TriggerParam();
        String uuid = CommonUtil.getUuid();
        int id = Hashing.murmur3_32_fixed().hashString(uuid, StandardCharsets.UTF_8).asInt();
        // 任务ID
        triggerParam.setJobId(id);
        // 任务标识
        triggerParam.setExecutorHandler(name);
        // 任务参数
        triggerParam.setExecutorParams(params);
        // 任务阻塞策略，可选值参考 com.xxl.job.core.enums.ExecutorBlockStrategyEnum
        triggerParam.setExecutorBlockStrategy(ExecutorBlockStrategyEnum.COVER_EARLY.name());
        // 任务模式，可选值参考 com.xxl.job.core.glue.GlueTypeEnum
        triggerParam.setGlueType(GlueTypeEnum.BEAN.name());
        // GLUE脚本代码
        triggerParam.setGlueSource(null);
        // GLUE脚本更新时间，用于判定脚本是否变更以及是否需要刷新
        triggerParam.setGlueUpdatetime(System.currentTimeMillis());
        // 本次调度日志ID
        triggerParam.setLogId(triggerParam.getJobId());
        // 本次调度日志时间
        triggerParam.setLogDateTime(System.currentTimeMillis());
        return triggerParam;

    }
}
