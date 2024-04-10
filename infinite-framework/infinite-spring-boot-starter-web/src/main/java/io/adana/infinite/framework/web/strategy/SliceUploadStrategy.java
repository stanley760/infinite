package io.adana.infinite.framework.web.strategy;

import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;

import java.io.File;

/**
 * @author stanley
 * @version v1.0
 * @description upload the file with slicing of file
 * @date 2024/03/16 11:31
 **/
public interface SliceUploadStrategy {


    File createFile(FileUploadRequestDTO param);
}
