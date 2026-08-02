package io.adana.infinite.framework.web.file;

import io.adana.infinite.framework.web.domain.dto.FileUploadDTO;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.domain.po.FileUploadProperties;
import io.adana.infinite.framework.web.service.strategy.StrategyBizHandleService;
import io.adana.infinite.framework.web.service.strategy.StrategyHandleService;
import io.adana.infinite.framework.web.strategy.file.MappedByteBufferStrategy;
import io.adana.infinite.framework.web.strategy.file.RandomFileUploadStrategy;
import io.adana.infinite.framework.web.utils.FilePathUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * @author ywb
 * @version 1.0
 * @description:
 * @date 2025-02-28 14:36
 */
public class FileServerTest {

    @Test
    public void testbusinessHandleChooser() {
        StrategyHandleService<FileUploadRequestDTO, FileUploadDTO> businessHandlerChooser =
                new StrategyHandleService<>();
        List<StrategyBizHandleService<FileUploadRequestDTO, FileUploadDTO>> businessHandlers =
                new ArrayList<>();

        FileUploadProperties properties = new FileUploadProperties();
        properties.setDefaultChunkSize(12L);
        properties.setQueueMaxSize(123);
        properties.setThreadMaxSize(12);
        properties.setUploadWindowRoot("/tmp");
        properties.setUploadRootDir("/tmp");
        FilePathUtil filePathUtil = new FilePathUtil(properties);

        businessHandlers.add(new RandomFileUploadStrategy(filePathUtil, properties));
        businessHandlers.add(new MappedByteBufferStrategy(filePathUtil, properties));
        businessHandlerChooser.setBizHandleMap(businessHandlers);

        StrategyBizHandleService<FileUploadRequestDTO, FileUploadDTO> randomFileUpload =
                businessHandlerChooser.businessHandleChooser(UploadMode.RANDOM_ACCESS.getValue());

        Assertions.assertInstanceOf(RandomFileUploadStrategy.class, randomFileUpload);
    }
}
