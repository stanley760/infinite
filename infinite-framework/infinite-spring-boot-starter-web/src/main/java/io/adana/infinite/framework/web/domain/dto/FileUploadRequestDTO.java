package io.adana.infinite.framework.web.domain.dto;

import lombok.Data;

import java.io.File;

/**
 * @author stanley
 * @version v1.0
 * @description parameters with uploading the file
 * @date 2024/03/16 11:47
 **/
@Data

public class FileUploadRequestDTO {

    private Long chunkSize;

    private String path;

    private File file;
}
