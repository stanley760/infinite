package io.adana.infinite.framework.web.service.file.callback;

import io.adana.infinite.framework.web.domain.dto.FileUploadDTO;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.service.file.FileUploadStrategyRouter;
import java.util.concurrent.Callable;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * @author ywb
 * @date 2025-02-28 11:16
 * @version 1.0
 */
@NoArgsConstructor
@AllArgsConstructor
public class FileCallback implements Callable<FileUploadDTO> {

    private FileUploadRequestDTO param;

    private UploadMode mode;

    private FileUploadStrategyRouter uploadStrategyRouter;

    @Override
    public FileUploadDTO call() throws Exception {

        return uploadStrategyRouter.get(mode).deal(param);
    }
}
