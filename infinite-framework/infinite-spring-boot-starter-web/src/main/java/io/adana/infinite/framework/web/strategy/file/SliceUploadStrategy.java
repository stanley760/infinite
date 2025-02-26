package io.adana.infinite.framework.web.strategy.file;

import io.adana.infinite.framework.web.domain.dto.FileUploadDTO;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;

import java.io.IOException;

/**
 * @author ywb
 * @description: super interface of file upload strategy
 * @datetime 2025-02-26 11:01
 * @version: 1.0
 */
public interface SliceUploadStrategy {

    FileUploadDTO sliceUpload(FileUploadRequestDTO param) throws IOException;
}
