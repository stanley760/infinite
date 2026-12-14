package io.adana.infinite.system.infrastructure.persistence.tenant;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import io.adana.infinite.system.infrastructure.persistence.user.UserEntity;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.apache.ibatis.type.StringTypeHandler;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-23 17:07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_tenant", schema = "infinite")
public class TenantEntity extends BaseEntity<TenantEntity> {

    /** 套餐编号 - 系统 */
    public static final Long PACKAGE_ID_SYSTEM = 0L;

    /** 租户名，唯一 */
    private String name;

    /**
     * 租户编码，全局唯一
     *
     * <p>登录页「企业代码」识别租户的依据；小写字母 / 数字 / 中划线，创建后不可修改。
     */
    private String code;

    /**
     * 联系人的用户编号
     *
     * <p>关联 {@link UserEntity#getId()}
     */
    private Long contactUserId;

    /** 联系人 */
    private String contactName;

    /** 联系手机 */
    private String contactMobile;

    /**
     * 租户状态
     *
     * <p>枚举 {@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum}
     */
    private Integer status;

    /**
     * 绑定域名列表
     *
     * <p>已废弃：域名改由 {@code t_tenant_domain} 维护（可建唯一索引、可按域名检索），本字段不再读取。
     *
     * <p>1. 考虑到对微信小程序的兼容，也允许传递 appid 2. 为什么是数组，考虑到管理后台、会员前台都有独立的域名，又或者多个管理后台
     */
    @Deprecated
    @Column(typeHandler = StringTypeHandler.class)
    private List<String> websites;

    /**
     * 租户套餐编号
     *
     * <p>关联 {@link TenantPackageEntity#getId()} 特殊逻辑：系统内置租户，不使用套餐，暂时使用 {@link #PACKAGE_ID_SYSTEM}
     * 标识
     */
    private Long packageId;

    /**
     * 注册策略
     *
     * <p>枚举 {@link io.adana.infinite.system.dto.enums.TenantRegisterTypeEnum}
     */
    private Integer registerType;

    /** 过期时间 */
    private LocalDateTime expireTime;

    /** 账号数量 */
    private Integer accountCount;
}
