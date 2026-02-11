package io.adana.infinite.system.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户导入结果响应
 * <p>
 * 返回导入的统计信息和失败详情
 * </p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户导入结果响应")
public class UserImportResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "创建成功的用户名列表")
    @Builder.Default
    private List<String> createUsernames = new ArrayList<>();

    @Schema(description = "更新成功的用户名列表")
    @Builder.Default
    private List<String> updateUsernames = new ArrayList<>();

    @Schema(description = "失败的用户名及原因")
    @Builder.Default
    private Map<String, String> failureUsernames = new LinkedHashMap<>();

    /**
     * 获取成功数量
     */
    public int getSuccessCount() {
        return createUsernames.size() + updateUsernames.size();
    }

    /**
     * 获取失败数量
     */
    public int getFailureCount() {
        return failureUsernames.size();
    }
}
