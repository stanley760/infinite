package io.adana.infinite.system.infrastructure.persistence.cache;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 缓存统计快照实体（时序数据，定时清理）。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_cache_stat", schema = "infinite")
public class CacheStatEntity extends BaseEntity<CacheStatEntity> {

    @Column("app_name")
    private String appName;

    @Column("instance_id")
    private String instanceId;

    @Column("tenant_id")
    private Long tenantId;

    @Column("group_name")
    private String groupName;

    @Column("cache_name")
    private String cacheName;

    @Column("stat_start")
    private LocalDateTime statStart;

    @Column("stat_end")
    private LocalDateTime statEnd;

    @Column("get_hit")
    private Long getHit;

    @Column("get_miss")
    private Long getMiss;

    @Column("get_expire")
    private Long getExpire;

    @Column("get_fail")
    private Long getFail;

    @Column("put_success")
    private Long putSuccess;

    @Column("put_fail")
    private Long putFail;

    @Column("remove_success")
    private Long removeSuccess;

    @Column("remove_fail")
    private Long removeFail;

    @Column("load_success")
    private Long loadSuccess;

    @Column("load_fail")
    private Long loadFail;

    @Column("avg_get_time")
    private Double avgGetTime;

    @Column("avg_put_time")
    private Double avgPutTime;

    @Column("hit_rate")
    private Double hitRate;

    @Column("qps")
    private Double qps;

    @Column("put_tps")
    private Double putTps;
}
