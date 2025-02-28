package io.adana.infinite.framework.web.domain.po;

import io.adana.infinite.framework.common.domain.consts.FileConstant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author ywb
 * @description:
 * @datetime 2025-02-26 16:51
 * @version: 1.0
 */
@Getter
@Setter
@ConfigurationProperties(prefix = FileConstant.FILE_UPLOAD_PREFIX)
public class FileUploadProperties {

    @Value("${infinite.file.upload.chunkSize}")
    private Long defaultChunkSize;

    @Value("${infinite.file.upload.root.dir}")
    private String uploadRootDir;

    @Value("${infinite.file.upload.window.root}")
    private String uploadWindowRoot;

    @Value("${infinite.file.upload.thread.maxSize}")
    private Integer threadMaxSize;

    @Value("${infinite.file.upload.queue.maxSize}")
    private Integer queueMaxSize;
}
