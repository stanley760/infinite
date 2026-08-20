package io.adana.infinite.framework.web.file;

import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.domain.po.FileUploadProperties;
import io.adana.infinite.framework.web.service.file.FileUploadStrategyRouter;
import io.adana.infinite.framework.web.strategy.file.MappedByteBufferStrategy;
import io.adana.infinite.framework.web.strategy.file.RandomFileUploadStrategy;
import io.adana.infinite.framework.web.template.SliceUploadTemplate;
import io.adana.infinite.framework.web.utils.FilePathUtil;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * @author ywb
 * @version 1.0
 * @description:
 * @date 2025-02-28 14:36
 */
public class FileServerTest {

    @Test
    public void testFileUploadStrategyRouter() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setDefaultChunkSize(12L);
        properties.setQueueMaxSize(123);
        properties.setThreadMaxSize(12);
        properties.setUploadWindowRoot("/tmp");
        properties.setUploadRootDir("/tmp");
        FilePathUtil filePathUtil = new FilePathUtil(properties);

        FileUploadStrategyRouter router =
                new FileUploadStrategyRouter(
                        List.of(
                                new RandomFileUploadStrategy(filePathUtil, properties),
                                new MappedByteBufferStrategy(filePathUtil, properties)));

        SliceUploadTemplate randomStrategy = router.get(UploadMode.RANDOM_ACCESS);
        SliceUploadTemplate mappedStrategy = router.get(UploadMode.MAPPED_BYTEBUFFER);

        Assertions.assertInstanceOf(RandomFileUploadStrategy.class, randomStrategy);
        Assertions.assertInstanceOf(MappedByteBufferStrategy.class, mappedStrategy);
        Assertions.assertThrows(IllegalArgumentException.class, () -> router.get(null));
    }

    @Test
    public void testDuplicateModeRejected() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setDefaultChunkSize(12L);
        properties.setQueueMaxSize(123);
        properties.setThreadMaxSize(12);
        properties.setUploadWindowRoot("/tmp");
        properties.setUploadRootDir("/tmp");
        FilePathUtil filePathUtil = new FilePathUtil(properties);

        Assertions.assertThrows(
                IllegalStateException.class,
                () ->
                        new FileUploadStrategyRouter(
                                List.of(
                                        new RandomFileUploadStrategy(filePathUtil, properties),
                                        new RandomFileUploadStrategy(filePathUtil, properties))));
    }

    @Test
    public void testStrategyDealType() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setDefaultChunkSize(12L);
        properties.setQueueMaxSize(123);
        properties.setThreadMaxSize(12);
        properties.setUploadWindowRoot("/tmp");
        properties.setUploadRootDir("/tmp");
        FilePathUtil filePathUtil = new FilePathUtil(properties);

        FileUploadStrategyRouter router =
                new FileUploadStrategyRouter(
                        List.of(new RandomFileUploadStrategy(filePathUtil, properties)));

        Assertions.assertEquals(
                UploadMode.RANDOM_ACCESS, router.get(UploadMode.RANDOM_ACCESS).getMode());
    }
}
