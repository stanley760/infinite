package io.adana.infinite.framework.cache.admin.governance;

import io.adana.infinite.framework.cache.config.CacheAnnotationConfig;
import io.adana.infinite.framework.cache.config.CacheInvokeConfig;
import io.adana.infinite.framework.cache.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.strategy.CacheHandleStrategy;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * 治理策略（P3）：优先级最高（-100）。
 *
 * <p>supports 仅在「ENFORCE 且目标命名空间未批准」时返回 true 拦截整次调用（绕过缓存直查业务）； OBSERVE 模式下记录违例后放行，交由内置策略继续。未加载策略时
 * fail-open 不拦截。
 *
 * <p>覆盖三类操作的目标命名空间：@Cached / @CacheUpdate / @CacheInvalidate。
 *
 * @author stanley
 */
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class CacheGovernanceHandleStrategy<K, V> implements CacheHandleStrategy<K, V> {

    private final CacheGovernancePolicyHolder holder;

    public CacheGovernanceHandleStrategy(CacheGovernancePolicyHolder holder) {
        this.holder = holder;
    }

    @Override
    public int getPriority() {
        return -100;
    }

    @Override
    public boolean supports(CacheInvokeConfig<K, V> config) {
        if (!holder.isActive()) {
            return false;
        }
        boolean deny = false;
        for (String[] target : targets(config)) {
            CacheGovernancePolicyHolder.Decision decision = holder.decide(target[0], target[1]);
            if (decision == CacheGovernancePolicyHolder.Decision.DENY) {
                deny = true;
            } else if (decision == CacheGovernancePolicyHolder.Decision.OBSERVE_VIOLATION) {
                holder.recordViolation(target[0], target[1]);
            }
        }
        return deny;
    }

    @Override
    public Object execute(CacheInvokeContext<K, V> context) throws Throwable {
        // 未审批命名空间：绕过缓存，直接执行业务方法
        log.debug("[cache-admin] governance deny, bypass cache: {}", context.getMethod());
        return context.getInvoker().invoke();
    }

    /** 收集本次调用触及的全部命名空间（去重） */
    private List<String[]> targets(CacheInvokeConfig<K, V> config) {
        Set<String> seen = new LinkedHashSet<>();
        List<String[]> targets = new ArrayList<>();
        collect(config.getCacheExtendAnnotationConfig(), seen, targets);
        collect(config.getUpdateAnnoConfig(), seen, targets);
        if (config.getInvalidateAnnoConfigs() != null) {
            for (CacheAnnotationConfig inv : config.getInvalidateAnnoConfigs()) {
                collect(inv, seen, targets);
            }
        }
        return targets;
    }

    private void collect(CacheAnnotationConfig cfg, Set<String> seen, List<String[]> targets) {
        if (cfg == null || cfg.getGroup() == null || cfg.getName() == null) {
            return;
        }
        if (seen.add(cfg.getGroup() + "/" + cfg.getName())) {
            targets.add(new String[] {cfg.getGroup(), cfg.getName()});
        }
    }
}
