package io.adana.infinite.framework.common.system.file;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.file.dto.FileInfoCreateReqDTO;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @description: 文件信息 RPC 服务降级工厂
 * @date 2026-07-28
 * @version 1.0
 */
@Component
public class FileInfoCommonApiFallbackFactory implements FallbackFactory<FileInfoCommonApi> {
    @Override
    public FileInfoCommonApi create(Throwable cause) {
        return new FileInfoCommonApi() {
            @Override
            public BaseResponse<Long> createFileInfo(FileInfoCreateReqDTO reqDTO) {
                throw new ServerException(
                        "system服务 ---- 创建文件信息接口 ----服务降级: " + cause.getCause(), cause);
            }
        };
    }
}
