package io.adana.infinite.system.domain.model.aggregate;

import com.alibaba.nacos.common.utils.StringUtils;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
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
 *   <li>状态管理：status、validateStatus、onStatusChanging、changeStatus、isEnabled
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
    private String creatorName;
    @Setter private LocalDateTime updateTime;
    @Setter private Long updaterId;
    @Setter private String updaterName;
    @Setter private Integer delFlag;

    // ===== 通用状态 =====
    protected Integer status;

    // ===== 领域事件（临时存储，发布后清空） =====
    private transient List<Object> domainEvents;

    protected AggregateRoot() {
        this.domainEvents = new ArrayList<>();
        this.createTime = LocalDateTime.now();
        this.delFlag = 0;
        this.status = CommonStatusEnum.ENABLE.getStatus();
    }

    /**
     * 初始化创建者信息
     *
     * <p>在工厂方法中调用一次，同时设置 creator 和 updater
     *
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     */
    protected void initCreator(Long creatorId, String creatorName) {
        this.creatorId = creatorId;
        this.creatorName = creatorName;
        this.updaterId = creatorId;
        this.updaterName = creatorName;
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
        this.updaterName = StringUtils.defaultIfEmpty(deletorName, "system");
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 恢复已删除的聚合
     *
     * @param restorerId 恢复者ID
     * @param restorerName 恢复者名称
     */
    public void restore(Long restorerId, String restorerName) {
        this.delFlag = 0;
        this.updaterId = restorerId;
        this.updaterName = restorerName;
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

    // ===== 状态管理 =====

    /**
     * 校验状态值是否合法
     *
     * <p>默认使用 {@link CommonStatusEnum} 校验，子类可覆写（如 User 使用 UserStatusEnum）
     *
     * @param status 待校验的状态值
     */
    protected void validateStatus(Integer status) {
        if (status != null
                && !CommonStatusEnum.isEnable(status)
                && !CommonStatusEnum.isDisable(status)) {
            throw new IllegalArgumentException(
                    "状态值不合法，仅支持: " + Arrays.toString(CommonStatusEnum.ARRAYS));
        }
    }

    /**
     * 状态变更前的钩子，子类可覆写添加业务守卫
     *
     * <p>例如 Role 覆写此方法添加"系统内置角色不能禁用"的守卫
     *
     * @param currentStatus 当前状态
     * @param newStatus 新状态
     */
    protected void onStatusChanging(Integer currentStatus, Integer newStatus) {
        // 默认空实现
    }

    /**
     * 修改状态（模板方法）
     *
     * <p>流程：validateStatus → onStatusChanging → 赋值 → 更新时间
     *
     * @param newStatus 新状态值，null 时默认为 ENABLE
     */
    public void changeStatus(Integer newStatus) {
        validateStatus(newStatus);
        onStatusChanging(this.status, newStatus);
        this.status = newStatus != null ? newStatus : CommonStatusEnum.ENABLE.getStatus();
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 检查是否启用
     *
     * @return 是否启用且未删除
     */
    public boolean isEnabled() {
        return !isDeleted() && CommonStatusEnum.isEnable(this.status);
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
