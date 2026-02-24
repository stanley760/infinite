package io.adana.infinite.framework.web.service.file.callback;

import io.adana.infinite.framework.web.context.FileUploadContext;
import io.adana.infinite.framework.web.domain.dto.FileUploadDTO;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.concurrent.Callable;

/**
 * @author ywb
 * @description:
 * @datetime 2025-02-28 11:16
 * @version: 1.0
 */
@NoArgsConstructor
@AllArgsConstructor
public class FileCallback implements Callable<FileUploadDTO> {

    private FileUploadRequestDTO param;

    private String name;

    @Override
    public FileUploadDTO call() throws Exception {

        return FileUploadContext.INSTANCE.getInstance(name).deal(param);
    }
}
