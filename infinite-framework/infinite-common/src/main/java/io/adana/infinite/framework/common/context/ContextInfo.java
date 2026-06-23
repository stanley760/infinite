package io.adana.infinite.framework.common.context;

/**
 * 上下文信息 DTO — 承载需要跨 RPC 传播的业务上下文字段
 *
 * <p>包含用户身份的核心维度：userId、tenantId、deptId、userType。 这些字段通过 Dubbo Attachment 机制在 Consumer → Provider
 * 之间传播。
 *
 * <p>所有字段均为 String 类型，以适应 Attachment 的字符串传输特性， 并通过 null 表示"未设置"，避免空字符串的歧义。
 *
 * @author stanley
 */
public class ContextInfo {

    /** 用户编号 */
    private final String userId;

    /** 租户编号 */
    private final String tenantId;

    /** 部门编号 */
    private final String deptId;

    /** 用户类型 */
    private final String userType;

    /**
     * 构造上下文信息
     *
     * @param userId 用户编号，可为 null
     * @param tenantId 租户编号，可为 null
     * @param deptId 部门编号，可为 null
     * @param userType 用户类型，可为 null
     */
    public ContextInfo(String userId, String tenantId, String deptId, String userType) {
        this.userId = userId;
        this.tenantId = tenantId;
        this.deptId = deptId;
        this.userType = userType;
    }

    public String getUserId() {
        return userId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getDeptId() {
        return deptId;
    }

    public String getUserType() {
        return userType;
    }

    @Override
    public String toString() {
        return "ContextInfo{"
                + "userId='"
                + userId
                + '\''
                + ", tenantId='"
                + tenantId
                + '\''
                + ", deptId='"
                + deptId
                + '\''
                + ", userType='"
                + userType
                + '\''
                + '}';
    }
}
