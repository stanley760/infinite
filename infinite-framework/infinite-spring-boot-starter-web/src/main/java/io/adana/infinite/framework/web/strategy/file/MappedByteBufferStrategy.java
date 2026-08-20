package io.adana.infinite.framework.web.strategy.file;

import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.domain.po.FileUploadProperties;
import io.adana.infinite.framework.web.template.SliceUploadTemplate;
import io.adana.infinite.framework.web.utils.FilePathUtil;
import io.adana.infinite.framework.web.utils.FileUtil;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * @author ywb
 * @date 2025-02-26 16:41
 * @version 1.0
 */
@Slf4j
@Component
public class MappedByteBufferStrategy extends SliceUploadTemplate {

    private final FilePathUtil filePathUtil;

    private final FileUploadProperties properties;

    public MappedByteBufferStrategy(FilePathUtil filePathUtil, FileUploadProperties properties) {
        super(UploadMode.MAPPED_BYTEBUFFER);
        this.filePathUtil = filePathUtil;
        this.properties = properties;
    }

    @Override
    public boolean upload(FileUploadRequestDTO param) {

        RandomAccessFile accessFile = null;
        FileChannel channel = null;
        MappedByteBuffer mappedByteBuffer = null;
        try {
            String path = filePathUtil.getPath(param);
            File tmpFile = super.createTmpFile(param);
            accessFile = new RandomAccessFile(tmpFile, "rw");
            channel = accessFile.getChannel();

            long chunkSize =
                    Objects.isNull(param.getChunkSize())
                            ? properties.getDefaultChunkSize() * 1024 * 1024
                            : param.getChunkSize();
            // 写入该分片数据
            long offset = chunkSize * param.getChunk();
            byte[] fileData = param.getFile().getBytes();
            mappedByteBuffer = channel.map(FileChannel.MapMode.READ_WRITE, offset, fileData.length);
            mappedByteBuffer.put(fileData);
            return super.checkAndSetUploadProgress(param, path);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        } finally {
            FileUtil.freedMappedByteBuffer(mappedByteBuffer);
            FileUtil.close(channel);
            FileUtil.close(accessFile);
        }

        return false;
    }
}
