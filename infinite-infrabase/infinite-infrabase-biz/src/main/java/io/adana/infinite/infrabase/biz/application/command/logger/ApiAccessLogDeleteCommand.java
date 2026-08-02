package io.adana.infinite.infrabase.biz.application.command.logger;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 删除命令传入参数
 *
 * @author stanley
 * @version v1.0
 * @date 2026/08/02 17:03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除访问日志命令")
public class ApiAccessLogDeleteCommand implements Serializable {

    @Serial private static final long serialVersionUID = 8006944089211806739L;

    @Schema(description = "日志id")
    private Long logId;

    @Schema(description = "日志id列表")
    private List<Long> logIds;
}
