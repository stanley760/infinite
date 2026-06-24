package io.adana.infinite.framework.web.service.file;

import io.adana.infinite.framework.web.domain.dto.FileUploadDTO;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import java.io.IOException;

public interface FileService {

    /**
     * 文件上传
     *
     * @param params 文件上传请求参数
     * @return 文件上传结果
     * @throws IOException 文件上传异常
     */
    FileUploadDTO upload(FileUploadRequestDTO params) throws IOException;

    /**
     * 文件切片上传
     *
     * @param params 文件切片上传请求参数
     * @return 文件切片上传结果
     */
    FileUploadDTO sliceUpload(FileUploadRequestDTO params);

    /**
     * 检查文件MD5值是否相同，如果相同则返回已存在的文件路径
     *
     * @param params 文件上传请求参数
     * @return 文件上传结果
     * @throws IOException 文件上传异常
     */
    FileUploadDTO checkFileMd5(FileUploadRequestDTO params) throws IOException;
}
