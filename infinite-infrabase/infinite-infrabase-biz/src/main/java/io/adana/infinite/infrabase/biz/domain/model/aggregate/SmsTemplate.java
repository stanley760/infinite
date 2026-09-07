package io.adana.infinite.infrabase.biz.domain.model.aggregate;

import com.alibaba.fastjson.JSON;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 短信模板聚合根
 *
 * <p>业务编码 → 渠道上的厂商模板ID 映射。{@code content} 仅预览对齐用，真实短信内容以厂商侧审核版本为准。
 *
 * @author stanley
 */
@Getter
public class SmsTemplate {

    private Long id;

    private String name;

    /** 业务编码（唯一，对应 {@code SmsSceneEnum.templateCode}） */
    private String code;

    /** 所属渠道 */
    private Long channelId;

    /** 厂商侧模板ID */
    private String providerTemplateId;

    /** 模板内容（占位符如 {code}，仅预览用） */
    @Setter private String content;

    /** 参数名列表（JSON 数组字符串，如 ["code"]，顺序即腾讯云 TemplateParamSet 顺序） */
    @Setter private String params;

    /** 状态：0-停用，1-启用 */
    @Setter private Integer status;

    @Setter private String remark;

    @Setter private String name;

    @Setter private String code;

    @Setter private Long channelId;

    @Setter private String providerTemplateId;

    public boolean isEnabled() {
        return Integer.valueOf(1).equals(status);
    }

    /** 参数名列表（按定义顺序） */
    public List<String> paramNames() {
        return JSON.parseArray(params, String.class);
    }

    /** 持久化层 insert 后回填ID */
    public void assignId(Long id) {
        this.id = id;
    }

    public static SmsTemplate create(
            String name,
            String code,
            Long channelId,
            String providerTemplateId,
            String content,
            String params,
            Integer status,
            String remark) {
        SmsTemplate template = new SmsTemplate();
        template.name = name;
        template.code = code;
        template.channelId = channelId;
        template.providerTemplateId = providerTemplateId;
        template.content = content;
        template.params = params;
        template.status = status;
        template.remark = remark;
        return template;
    }
}
