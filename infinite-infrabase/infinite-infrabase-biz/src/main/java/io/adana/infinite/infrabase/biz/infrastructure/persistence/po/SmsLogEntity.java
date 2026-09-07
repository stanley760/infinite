package io.adana.infinite.infrabase.biz.infrastructure.persistence.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * SmsLog PO（发送日志只增不改，无 updater/deleted 语义）
 *
 * @author stanley
 */
@Data
@Table("t_infra_sms_log")
public class SmsLogEntity {

    @Id(keyType = KeyType.Generator, value = "definedId")
    private Long id;

    private Long channelId;
    private Long templateId;
    private String mobile;
    private String params;
    private String apiCode;
    private String apiMsg;
    private Integer sendStatus;

    @Column(onInsertValue = "now()")
    private LocalDateTime createTime;

    @Column(isLarge = true)
    private String creator;

    @Column(isLogicDelete = true)
    private Integer deleted;
}
