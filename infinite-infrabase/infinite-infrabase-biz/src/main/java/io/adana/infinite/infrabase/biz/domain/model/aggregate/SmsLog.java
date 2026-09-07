package io.adana.infinite.infrabase.biz.domain.model.aggregate;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 短信发送日志聚合根
 *
 * <p>审计与排错用；验证码场景 params 脱敏为 ***。
 *
 * @author stanley
 */
@Getter
public class SmsLog {

    private Long id;

    private Long channelId;

    private Long templateId;

    private String mobile;

    /** 渲染参数(JSON，验证码场景脱敏) */
    private String params;

    private String apiCode;

    private String apiMsg;

    /** 发送状态：0-失败，1-成功 */
    private Integer sendStatus;

    /** 发送时间（持久化层回读） */
    @Setter private LocalDateTime createTime;

    public static SmsLog create(
            Long channelId,
            Long templateId,
            String mobile,
            String params,
            String apiCode,
            String apiMsg,
            Integer sendStatus) {
        SmsLog log = new SmsLog();
        log.channelId = channelId;
        log.templateId = templateId;
        log.mobile = mobile;
        log.params = params;
        log.apiCode = apiCode;
        log.apiMsg = apiMsg;
        log.sendStatus = sendStatus;
        return log;
    }

    /** 持久化层 insert 后回填ID */
    public void assignId(Long id) {
        this.id = id;
    }
}
