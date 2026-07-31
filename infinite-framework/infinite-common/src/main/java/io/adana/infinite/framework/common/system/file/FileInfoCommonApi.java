package io.adana.infinite.framework.common.system.file;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.file.dto.FileInfoCreateReqDTO;
import jakarta.validation.Valid;

/**
 * @author ss
 */
public interface FileInfoCommonApi {

    BaseResponse<Long> createFileInfo(@Valid FileInfoCreateReqDTO reqDTO);
}
