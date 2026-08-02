package io.adana.infinite.system.domain.model.valueobject;

/**
 * 操作详情值对象
 *
 * <p>封装操作日志的核心业务语义：模块类型、操作名、业务编号、操作内容、扩展字段。 描述"做了什么操作"，是操作日志最核心的信息。
 *
 * @author stanley
 */
public record OperateDetail(
        // 操作模块类型（如：订单、用户、角色）
        String type,
        // 操作名（如：创建订单、修改用户）
        String subType,
        // 操作模块业务编号
        Long bizId,
        // 操作内容，记录整个操作的明细
        String action,
        // 拓展字段（JSON 格式），如 {"orderId": "1"}
        String extra) {

    public OperateDetail {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("操作模块类型不能为空");
        }
        if (subType == null || subType.isBlank()) {
            throw new IllegalArgumentException("操作名不能为空");
        }
        if (bizId == null) {
            throw new IllegalArgumentException("操作模块业务编号不能为空");
        }
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("操作内容不能为空");
        }
    }
}
