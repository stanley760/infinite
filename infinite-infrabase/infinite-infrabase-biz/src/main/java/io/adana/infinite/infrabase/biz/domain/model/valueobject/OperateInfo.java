package io.adana.infinite.infrabase.biz.domain.model.valueobject;

/**
 * 操作信息值对象
 *
 * <p>封装操作的业务语义：模块、名称、分类。 描述"做了什么操作"，在审计日志中作为核心业务标识。
 *
 * @author stanley
 */
public record OperateInfo(
        // 操作模块
        String operateModule,
        // 操作名
        String operateName,
        // 操作分类（枚举，参见 OperateTypeEnum）
        Integer operateType) {}
