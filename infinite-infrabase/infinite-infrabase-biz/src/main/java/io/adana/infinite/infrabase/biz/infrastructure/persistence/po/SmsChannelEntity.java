package io.adana.infinite.infrabase.biz.infrastructure.persistence.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * SmsChannelEntity PO
 *
 * @author stanley
 */
@Data
@Table("t_infra_sms_channel")
public class SmsChannelEntity {

    @Id(keyType = KeyType.Generator, value = "definedId")
    private Long id;

    private String name;
    private String provider;
    private String apiKey;
    private String apiSecret;
    private String sdkAppId;
    private String signName;
    private String callbackUrl;
    private Integer status;
    private String remark;

    @Column(onInsertValue = "now()")
    private LocalDateTime createTime;

    @Column(onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updateTime;

    @Column(isLarge = true)
    private String creator;

    @Column(isLarge = true)
    private String updater;

    @Column(isLogicDelete = true)
    private Integer deleted;
}
