package io.adana.infinite.system.domain.model.aggregate;

import com.alibaba.nacos.common.utils.StringUtils;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.ObjectUtils;

/**
 * 聚合根基类
 *
 * <p>提供所有聚合根共享的审计字段和领域事件管理，消除 User/Role/Menu 中的重复代码。
 *
 * <ul>
 *   <li>审计字段：createTime、creatorId、creatorName、updateTime、updaterId、updaterName、delFlag
 *   <li>领域事件：addDomainEvent、getDomainEvents、clearDomainEvents
 *   <li>逻辑删除：delete、restore、isDeleted
 * </ul>
 *
 * @author stanley
 */
@Getter
public abstract class AggregateRoot {

    // ===== 审计字段 =====
    @Setter private LocalDateTime createTime;
    private Long creatorId;
    @Setter private LocalDateTime updateTime;
    @Setter private Long updaterId;
    @Setter private Integer delFlag;

    // ===== 领域事件（临时存储，发布后清空） =====
    private transient List<Object> domainEvents;

    protected AggregateRoot() {
        this.domainEvents = new ArrayList<>();
        this.createTime = LocalDateTime.now();
        this.delFlag = 0;
    }

    // ===== 逻辑删除 / 恢复 =====

    /**
     * 逻辑删除
     *
     * <p>子类可覆写此方法添加业务守卫（如 Role 检查系统角色保护），然后调用 super.delete()
     *
     * @param deletorId 删除者ID
     * @param deletorName 删除者名称
     */
    public void delete(Long deletorId, String deletorName) {
        this.delFlag = 1;
        this.updaterId = ObjectUtils.getIfNull(deletorId, 0L);
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 恢复已删除的聚合
     *
     * @param restorerId 恢复者ID
     */
    public void restore(Long restorerId) {
        this.delFlag = 0;
        this.updaterId = restorerId;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 检查是否已删除
     *
     * @return 是否已删除
     */
    public boolean isDeleted() {
        return this.delFlag != null && this.delFlag == 1;
    }

    // ===== 领域事件管理 =====

    protected void addDomainEvent(Object event) {
        if (this.domainEvents == null) {
            this.domainEvents = new ArrayList<>();
        }
        this.domainEvents.add(event);
    }

    public List<Object> getDomainEvents() {
        return this.domainEvents != null
                ? new ArrayList<>(this.domainEvents)
                : Collections.emptyList();
    }

    public void clearDomainEvents() {
        if (this.domainEvents != null) {
            this.domainEvents.clear();
        }
    }
}
