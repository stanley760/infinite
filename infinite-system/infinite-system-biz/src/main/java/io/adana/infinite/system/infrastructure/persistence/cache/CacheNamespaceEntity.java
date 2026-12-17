package io.adana.infinite.system.infrastructure.persistence.cache;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 缓存命名空间审批实体（P3）。审批粒度=命名空间，非具体 key。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_cache_namespace", schema = "infinite")
public class CacheNamespaceEntity extends BaseEntity<CacheNamespaceEntity> {

    @Column("app_name")
    private String appName;

    @Column("group_name")
    private String groupName;

    @Column("cache_name")
    private String cacheName;

    /** 0-待审批 1-已批准 2-已拒绝 3-已禁用 */
    @Column("status")
    private Integer status;

    @Column("apply_reason")
    private String applyReason;

    @Column("applicant_id")
    private Long applicantId;

    @Column("approver_id")
    private Long approverId;

    @Column("approve_time")
    private LocalDateTime approveTime;

    @Column("remark")
    private String remark;
}
