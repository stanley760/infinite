package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import java.time.LocalDateTime;
import java.util.Arrays;
import lombok.Getter;

/**
 * 带状态管理的聚合根基类
 *
 * <p>在 {@link AggregateRoot} 基础上增加通用状态字段及状态变更模板方法。 仅适用于数据库中存在 status 字段的聚合根（如
 * User、Role、Menu、Post、Dept、FileInfo）。 不需要 status 的聚合根（如 OperateLog）应直接继承 {@link AggregateRoot}。
 *
 * <ul>
 *   <li>状态管理：status、validateStatus、onStatusChanging、changeStatus、isEnabled
 * </ul>
 *
 * @author stanley
 */
@Getter
public abstract class StatusAggregateRoot extends AggregateRoot {

    protected Integer status;

    protected StatusAggregateRoot() {
        super();
        this.status = CommonStatusEnum.ENABLE.getStatus();
    }

    protected void validateStatus(Integer status) {
        if (status != null
                && !CommonStatusEnum.isEnable(status)
                && !CommonStatusEnum.isDisable(status)) {
            throw new IllegalArgumentException(
                    "状态值不合法，仅支持: " + Arrays.toString(CommonStatusEnum.ARRAYS));
        }
    }

    protected void onStatusChanging(Integer currentStatus, Integer newStatus) {}

    public void changeStatus(Integer newStatus) {
        validateStatus(newStatus);
        onStatusChanging(this.status, newStatus);
        this.status = newStatus != null ? newStatus : CommonStatusEnum.ENABLE.getStatus();
        this.setUpdateTime(LocalDateTime.now());
    }

    public boolean isEnabled() {
        return !isDeleted() && CommonStatusEnum.isEnable(this.status);
    }
}
