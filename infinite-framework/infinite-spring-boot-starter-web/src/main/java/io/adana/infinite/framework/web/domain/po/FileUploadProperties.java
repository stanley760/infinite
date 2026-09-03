package io.adana.infinite.framework.web.domain.po;

import io.adana.infinite.framework.common.domain.consts.FileConstant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author ywb
 * @date 2025-02-26 16:51
 * @version 1.0
 */
@Getter
@Setter
@ConfigurationProperties(prefix = FileConstant.FILE_UPLOAD_PREFIX)
public class FileUploadProperties {

    /** 默认分片大小（MB），前端请求未携带 chunkSize 时使用 */
    private Long defaultChunkSize = 5L;

    /** 上传根目录（Linux）；Windows 下实际路径 = upload-window-root + upload-root-dir */
    private String uploadRootDir = "/infinite/upload";

    /** Windows 盘符前缀（如 "D:"），非 Windows 环境不参与拼接 */
    private String uploadWindowRoot = "";

    /** 分片上传线程池大小 */
    private Integer threadMaxSize = 16;

    /** 分片上传等待队列长度 */
    private Integer queueMaxSize = 500;
}
