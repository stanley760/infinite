package io.adana.infinite.framework.web.strategy.file;

import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.domain.po.FileUploadProperties;
import io.adana.infinite.framework.web.template.SliceUploadTemplate;
import io.adana.infinite.framework.web.utils.FilePathUtil;
import io.adana.infinite.framework.web.utils.FileUtil;
import java.io.File;
import java.io.RandomAccessFile;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 分片上传策略实现类 存在一个位置指示器，指向当前读写处的位置，当前读写n个字节后，文件指示器将指向这n个字节后面的下一个字节处。
 * 刚打开文件时，文件指示器指向文件的开头处，可以移动文件指示器到新的位置，随后的读写操作将从新的位置开始
 *
 * @author ywb
 * @date 2025-02-26 10:59
 * @version 1.0
 */
@Slf4j
@Component
public class RandomFileUploadStrategy extends SliceUploadTemplate {

    private final FilePathUtil filePathUtil;

    private final FileUploadProperties poperties;

    public RandomFileUploadStrategy(FilePathUtil filePathUtil, FileUploadProperties poperties) {
        super(UploadMode.RANDOM_ACCESS);
        this.filePathUtil = filePathUtil;
        this.poperties = poperties;
    }

    @Override
    public boolean upload(FileUploadRequestDTO param) {
        RandomAccessFile accessTmpFile = null;

        try {
            String path = filePathUtil.getPath(param);
            File tmpFile = super.createTmpFile(param);
            accessTmpFile = new RandomAccessFile(tmpFile, "rw");
            // 这个必须与前端设定的值一致
            long chunkSize =
                    Objects.isNull(param.getChunkSize())
                            ? poperties.getDefaultChunkSize() * 1024 * 1024
                            : param.getChunkSize();
            long offset = chunkSize * param.getChunk();
            // 定位到该分片的偏移量
            accessTmpFile.seek(offset);
            // 写入该分片数据
            accessTmpFile.write(param.getFile().getBytes());

            return super.checkAndSetUploadProgress(param, path);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        } finally {
            FileUtil.close(accessTmpFile);
        }
        return false;
    }
}
