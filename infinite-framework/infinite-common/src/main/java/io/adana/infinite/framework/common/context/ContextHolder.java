package io.adana.infinite.framework.common.context;

/**
 * 上下文持有者接口 — 用于从当前线程提取业务上下文信息
 * <p>
 * 典型场景：RPC Consumer 端在发起调用前，通过此接口提取当前线程的用户身份信息，
 * 并将其注入到 Invocation Attachment 中传播给 Provider 端。
 * </p>
 * <p>
 * 使用方只需在 Spring 配置中提供一个此接口的 Bean，
 * {@code ContextPropagationConsumerFilter} 会自动发现并使用，无需手动注册。
 * 当 {@code infinite-spring-boot-starter-security} 与 {@code infinite-spring-boot-starter-rpc}
 * 同时在 classpath 时，框架会自动注册默认实现，业务无需任何配置。
 * </p>
 * <p>
 * 如需自定义上下文提取逻辑，定义自己的 Bean 即可覆盖默认实现（{@code @ConditionalOnMissingBean}）：
 * <pre>
 * &#64;Bean
 * public ContextHolder contextHolder() {
 *     return () -&gt; {
 *         // 自定义提取逻辑
 *         LoginUser user = SecurityFrameworkUtil.getLoginUser();
 *         if (user == null) return null;
 *         return new ContextInfo(
 *             String.valueOf(user.getId()),
 *             user.getTenantId() != null ? String.valueOf(user.getTenantId()) : null,
 *             SecurityFrameworkUtil.getLoginUserDeptId() != null ? String.valueOf(SecurityFrameworkUtil.getLoginUserDeptId()) : null,
 *             user.getUserType() != null ? String.valueOf(user.getUserType()) : null
 *         );
 *     };
 * }
 * </pre>
 * </p>
 *
 * @author stanley
 * @see ContextInfo
 */
@FunctionalInterface
public interface ContextHolder {

    /**
     * 提取当前线程的上下文信息
     *
     * @return 上下文信息，如果无用户上下文则返回 null
     */
    ContextInfo extract();
}
