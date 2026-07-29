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

    private Long defaultChunkSize;

    private String uploadRootDir;

    private String uploadWindowRoot;

    private Integer threadMaxSize;

    private Integer queueMaxSize;
}
