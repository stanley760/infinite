package io.adana.infinite.system.application.command.fileinfo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 创建文件信息命令 */
@Data
@Schema(description = "创建文件信息命令")
public class FileInfoCreateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "原始文件名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "文件名不能为空")
    @Size(max = 255, message = "文件名长度不能超过255个字符")
    private String fileName;

    @Schema(description = "存储路径", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "文件路径不能为空")
    @Size(max = 512, message = "文件路径长度不能超过512个字符")
    private String filePath;

    @Schema(description = "文件大小(字节)", example = "1024")
    private long fileSize;

    @Schema(description = "文件扩展名", example = "pdf")
    @Size(max = 32, message = "文件扩展名长度不能超过32个字符")
    private String fileExt;

    @Schema(description = "文件MD5", example = "d41d8cd98f00b204e9800998ecf8427e")
    @Size(max = 64, message = "MD5长度不能超过64个字符")
    private String md5;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
