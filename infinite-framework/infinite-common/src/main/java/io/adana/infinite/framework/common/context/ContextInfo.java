package io.adana.infinite.framework.common.context;

/**
 * @author ss
 */
public class ContextInfo {

    private final String userId;
    private final String tenantId;
    private final String deptId;
    private final String userType;
    private final boolean dataPermissionDisabled;

    public ContextInfo(String userId, String tenantId, String deptId, String userType) {
        this(userId, tenantId, deptId, userType, false);
    }

    public ContextInfo(
            String userId,
            String tenantId,
            String deptId,
            String userType,
            boolean dataPermissionDisabled) {
        this.userId = userId;
        this.tenantId = tenantId;
        this.deptId = deptId;
        this.userType = userType;
        this.dataPermissionDisabled = dataPermissionDisabled;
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

    public boolean isDataPermissionDisabled() {
        return dataPermissionDisabled;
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
                + ", dataPermissionDisabled="
                + dataPermissionDisabled
                + '}';
    }
}
