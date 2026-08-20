package io.adana.infinite.framework.web.service.file.impl;

import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.common.domain.consts.FileConstant;
import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.DateUtil;
import io.adana.infinite.framework.common.utils.file.YmlUtil;
import io.adana.infinite.framework.web.domain.dto.FileUploadDTO;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import io.adana.infinite.framework.web.domain.enums.FileCheckMd5Status;
import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.exception.FileException;
import io.adana.infinite.framework.web.service.file.FileService;
import io.adana.infinite.framework.web.service.file.FileUploadStrategyRouter;
import io.adana.infinite.framework.web.service.file.callback.FileCallback;
import io.adana.infinite.framework.web.utils.FilePathUtil;
import io.adana.infinite.framework.web.utils.FileUtil;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * @author ywb
 * @date 2025-02-28 11:00
 * @version 1.0
 */
@Slf4j
@Service
public class FileServiceImpl implements FileService {
    private final Cache<String, String> cache;

    private final FilePathUtil filePathUtil;

    private final FileUploadStrategyRouter uploadStrategyRouter;

    private final AtomicInteger atomicInteger = new AtomicInteger(0);

    public FileServiceImpl(
            @Qualifier("fileUploadCache") Cache<String, String> cache,
            FilePathUtil filePathUtil,
            FileUploadStrategyRouter uploadStrategyRouter) {
        this.cache = cache;
        this.filePathUtil = filePathUtil;
        this.uploadStrategyRouter = uploadStrategyRouter;
    }

    private final ExecutorService executorService =
            Executors.newFixedThreadPool(
                    Integer.parseInt(
                            Objects.requireNonNull(
                                            YmlUtil.getValue("infinite.file.upload.thread.maxSize"))
                                    .toString()),
                    (r) -> {
                        String threadName = "uploadPool-" + atomicInteger.getAndIncrement();
                        Thread thread = new Thread(r);
                        thread.setName(threadName);
                        return thread;
                    });

    private final CompletionService<FileUploadDTO> completionService =
            new ExecutorCompletionService<>(
                    executorService,
                    new LinkedBlockingDeque<>(
                            Integer.parseInt(
                                    Objects.requireNonNull(
                                                    YmlUtil.getValue(
                                                            "infinite.file.upload.queue.maxSize"))
                                            .toString())));

    @Override
    public FileUploadDTO upload(FileUploadRequestDTO params) throws IOException {
        if (Objects.isNull(params.getFile())) {
            throw new ServerException(FileException.FILE_NOT_EMPTY);
        }
        params.setPath(FileUtil.trimDiagonal(params.getPath()));
        String md5 = FileUtil.getFileMd5(params.getFile());
        params.setMd5(md5);

        String filePath = filePathUtil.getPath(params);
        File targetFile = new File(filePath);
        if (!targetFile.exists()) {
            boolean mkFlag = targetFile.mkdirs();
            log.info("mkdirs:{}", mkFlag);
        }
        String path =
                filePath
                        + SymbolConstant.SYMBOL_FORWARDSLASH
                        + params.getFile().getOriginalFilename();
        FileOutputStream out = new FileOutputStream(path);
        out.write(params.getFile().getBytes());
        out.flush();
        FileUtil.close(out);

        cache.put(FileConstant.FILE_UPLOAD_STATUS + md5, "true");

        return FileUploadDTO.builder()
                .path(path)
                .currentTime(DateUtil.getCurrentTimeStamp())
                .uploadComplete(true)
                .build();
    }

    @Override
    public FileUploadDTO sliceUpload(FileUploadRequestDTO params) {
        try {
            completionService.submit(
                    new FileCallback(params, UploadMode.RANDOM_ACCESS, uploadStrategyRouter));

            return completionService.take().get();
        } catch (InterruptedException | ExecutionException e) {
            log.error(e.getMessage(), e);
            throw new ServerException(FileException.FILE_UPLOADING_ERROR);
        }
    }

    @Override
    public FileUploadDTO checkFileMd5(FileUploadRequestDTO param) throws IOException {
        Object uploadProgressObj = cache.get(FileConstant.FILE_UPLOAD_STATUS + param.getMd5());
        if (uploadProgressObj == null) {
            return FileUploadDTO.builder()
                    .code(FileCheckMd5Status.FILE_NO_UPLOAD.getValue())
                    .build();
        }
        String processingStr = uploadProgressObj.toString();
        boolean processing = Boolean.parseBoolean(processingStr);
        String value = String.valueOf(cache.get(FileConstant.FILE_MD5_KEY + param.getMd5()));
        return fillFileUploadDTO(param, processing, value);
    }

    /** 填充返回文件内容信息 */
    private FileUploadDTO fillFileUploadDTO(
            FileUploadRequestDTO param, boolean processing, String value) throws IOException {

        if (processing) {
            param.setPath(FileUtil.trimDiagonal(param.getPath()));
            String path = filePathUtil.getPath(param);
            return FileUploadDTO.builder()
                    .code(FileCheckMd5Status.FILE_UPLOADED.getValue())
                    .path(path)
                    .build();
        } else {
            java.io.File confFile = new java.io.File(value);
            byte[] completeList = FileUtils.readFileToByteArray(confFile);
            List<Integer> missChunkList = new LinkedList<>();
            for (int i = 0; i < completeList.length; i++) {
                if (completeList[i] != Byte.MAX_VALUE) {
                    missChunkList.add(i);
                }
            }
            return FileUploadDTO.builder()
                    .code(FileCheckMd5Status.FILE_UPLOAD_SOME.getValue())
                    .missChunks(missChunkList)
                    .build();
        }
    }
}
