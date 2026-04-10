// ============================================================
// 文件: sentinel-dashboard/src/main/java/com/alibaba/csp/sentinel/dashboard/controller/v2/FlowControllerV2.java
// 修改说明: 将默认的内存版 Provider/Publisher 切换为 Nacos 持久化版
// 只需修改以下两处 @Qualifier 注解的值即可，方法体无需改动
// ============================================================

// ---- 修改前 ----
@Autowired
@Qualifier("flowRuleDefaultProvider")
private DynamicRuleProvider<List<FlowRuleEntity>> ruleProvider;

@Autowired
@Qualifier("flowRuleDefaultPublisher")
private DynamicRulePublisher<List<FlowRuleEntity>> rulePublisher;

// ---- 修改后 ----
@Autowired
@Qualifier("flowRuleNacosProvider")
private DynamicRuleProvider<List<FlowRuleEntity>> ruleProvider;

@Autowired
@Qualifier("flowRuleNacosPublisher")
private DynamicRulePublisher<List<FlowRuleEntity>> rulePublisher;

// ============================================================
// 说明: FlowControllerV2 对应的前端路由默认被注释，需同步开启
// 文件: sentinel-dashboard/src/main/webapp/resources/app/scripts/directives/sidebar/sidebar.html
//
// 找到如下注释块并取消注释（原始源码已预留）:
//
// <!-- <li ui-sref-active="active">
//     <a ui-sref="dashboard.flow({app: entry.app})">
//         <i class="glyphicon glyphicon-filter"></i>&nbsp;&nbsp;流控规则 V2
//     </a>
// </li> -->
//
// 改为:
// <li ui-sref-active="active">
//     <a ui-sref="dashboard.flow({app: entry.app})">
//         <i class="glyphicon glyphicon-filter"></i>&nbsp;&nbsp;流控规则
//     </a>
// </li>
//
// 注意: 同时注释掉 V1 版本的流控规则菜单项，避免重复
// ============================================================
