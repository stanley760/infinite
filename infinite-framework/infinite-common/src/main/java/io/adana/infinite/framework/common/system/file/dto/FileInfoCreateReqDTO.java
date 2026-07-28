package io.adana.infinite.framework.common.system.file.dto;

import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 创建文件信息请求 DTO
 *
 * <p>用于跨服务 RPC 调用传递文件元数据
 *
 * @author stanley
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FileInfoCreateReqDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    /** 原始文件名 */
    private String fileName;

    /** 存储路径 */
    private String filePath;

    /** 文件大小(字节) */
    private long fileSize;

    /** 文件扩展名 */
    private String fileExt;

    /** 文件MD5 */
    private String md5;
}
