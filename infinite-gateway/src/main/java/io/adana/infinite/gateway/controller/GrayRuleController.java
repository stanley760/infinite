package io.adana.infinite.gateway.controller;

import io.adana.infinite.gateway.gray.GrayProperties;
import io.adana.infinite.gateway.gray.GrayRule;
import io.adana.infinite.gateway.gray.GrayRuleRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * 灰度规则只读查询端点（规则变更统一走 Nacos 配置发布，网关不提供写接口）
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/gateway/gray")
@RequiredArgsConstructor
public class GrayRuleController {

    private final GrayRuleRegistry grayRuleRegistry;
    private final GrayProperties grayProperties;

    /** 当前生效的灰度规则 */
    @GetMapping("/rules")
    public Flux<GrayRule> listRules() {
        log.info(
                "查询灰度规则: dataId={}, group={}",
                grayProperties.getDataId(),
                grayProperties.getGroup());
        return Flux.fromIterable(grayRuleRegistry.all());
    }
}
