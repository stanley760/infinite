package io.adana.infinite.system.infrastructure.persistence.logger;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 操作日志表
 *
 * @author ss
 */
@Data
@Accessors(chain = true)
@Table(value = "t_operate_log", schema = "infinite")
@EqualsAndHashCode(callSuper = true)
public class OperateLogEntity extends TenantBaseEntity<OperateLogEntity> {

    /** 链路追踪编号 */
    @Column("trace_id")
    private String traceId;

    /** 用户编号 关联 MemberEntity 的 id 属性，或者 UserEntity 的 id 属性 */
    @Column("user_id")
    private Long userId;

    /** 用户类型 关联 {@link io.adana.infinite.framework.common.domain.enums.UserTypeEnum} */
    @Column("user_type")
    private Integer userType;

    /** 操作模块类型 */
    @Column("type")
    private String type;

    /** 操作名 */
    @Column("sub_type")
    private String subType;

    /** 操作模块业务编号 */
    @Column("biz_id")
    private Long bizId;

    /** 日志内容，记录整个操作的明细 例如说，修改编号为 1 的用户信息，将性别从男改成女，将姓名从芋道改成源码。 */
    @Column("action")
    private String action;

    /** 拓展字段，有些复杂的业务，需要记录一些字段 ( JSON 格式 ) 例如说，记录订单编号，{ orderId: "1"} */
    @Column("extra")
    private String extra;

    /** 请求方法名 */
    @Column("request_method")
    private String requestMethod;

    /** 请求地址 */
    @Column("request_url")
    private String requestUrl;

    /** 用户 IP */
    @Column("user_ip")
    private String userIp;

    /** 浏览器 UA */
    @Column("user_agent")
    private String userAgent;
}
