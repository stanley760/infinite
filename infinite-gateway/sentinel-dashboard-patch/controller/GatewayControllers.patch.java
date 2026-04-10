// ============================================================
// 文件: sentinel-dashboard/src/main/java/com/alibaba/csp/sentinel/dashboard/controller/gateway/GatewayFlowRuleController.java
// 修改说明: 切换为 Nacos 持久化版 Provider/Publisher
// ============================================================

// ---- 修改前 ----
@Autowired
@Qualifier("gatewayFlowRuleDefaultProvider")
private DynamicRuleProvider<List<GatewayFlowRuleEntity>> ruleProvider;

@Autowired
@Qualifier("gatewayFlowRuleDefaultPublisher")
private DynamicRulePublisher<List<GatewayFlowRuleEntity>> rulePublisher;

// ---- 修改后 ----
@Autowired
@Qualifier("gatewayFlowRuleNacosProvider")
private DynamicRuleProvider<List<GatewayFlowRuleEntity>> ruleProvider;

@Autowired
@Qualifier("gatewayFlowRuleNacosPublisher")
private DynamicRulePublisher<List<GatewayFlowRuleEntity>> rulePublisher;

// ============================================================
// 文件: sentinel-dashboard/src/main/java/com/alibaba/csp/sentinel/dashboard/controller/gateway/GatewayApiController.java
// 修改说明: 切换为 Nacos 持久化版 Provider/Publisher
// ============================================================

// ---- 修改前 ----
@Autowired
@Qualifier("gatewayApiRuleDefaultProvider")
private DynamicRuleProvider<List<ApiDefinitionEntity>> ruleProvider;

@Autowired
@Qualifier("gatewayApiRuleDefaultPublisher")
private DynamicRulePublisher<List<ApiDefinitionEntity>> rulePublisher;

// ---- 修改后 ----
@Autowired
@Qualifier("gatewayApiRuleNacosProvider")
private DynamicRuleProvider<List<ApiDefinitionEntity>> ruleProvider;

@Autowired
@Qualifier("gatewayApiRuleNacosPublisher")
private DynamicRulePublisher<List<ApiDefinitionEntity>> rulePublisher;

// ============================================================
// 注意: 如果 GatewayFlowRuleController / GatewayApiController 中
// 没有使用 DynamicRuleProvider/Publisher 接口（部分版本直接调用
// InMemoryRuleRepositoryAdapter），则需要先重构为接口注入模式，
// 再切换 @Qualifier。具体以实际源码为准。
// ============================================================
