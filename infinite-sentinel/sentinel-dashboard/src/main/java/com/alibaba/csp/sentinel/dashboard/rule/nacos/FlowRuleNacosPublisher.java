package com.alibaba.csp.sentinel.dashboard.rule.nacos;

import com.alibaba.csp.sentinel.dashboard.datasource.entity.rule.FlowRuleEntity;
import com.alibaba.csp.sentinel.dashboard.rule.DynamicRulePublisher;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.fastjson.JSON;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.ConfigType;
import com.google.common.base.Preconditions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 将普通流控规则写入 Nacos
 * 供 FlowControllerV2 使用
 */
@Component("flowRuleNacosPublisher")
public class FlowRuleNacosPublisher implements DynamicRulePublisher<List<FlowRuleEntity>> {

    @Autowired
    private ConfigService configService;

    @Override
    public void publish(String appName, List<FlowRuleEntity> rules) throws Exception {
        Preconditions.checkNotNull(appName);
        Preconditions.checkNotNull(rules);

        List<FlowRule> flowRules = rules.stream()
                .map(FlowRuleEntity::toRule)
                .collect(Collectors.toList());

        configService.publishConfig(
                appName + NacosConfigUtil.FLOW_DATA_ID_POSTFIX,
                NacosConfigUtil.GROUP_ID,
                JSON.toJSONString(flowRules),
                ConfigType.JSON.getType()
        );
    }
}
