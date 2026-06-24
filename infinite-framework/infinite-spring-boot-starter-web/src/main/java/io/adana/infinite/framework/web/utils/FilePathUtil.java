package io.adana.infinite.framework.web.utils;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.utils.system.SystemUtil;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import io.adana.infinite.framework.web.domain.po.FileUploadProperties;
import java.io.File;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * @author ywb
 * @description:
 * @date 2025-02-26 12:49
 * @version 1.0
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class FilePathUtil implements ApplicationRunner {

    private final FileUploadProperties poperties;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        createUploadRootDir();
    }

    private void createUploadRootDir() {
        String path = getBasePath();
        File file = new File(path);
        if (!file.mkdirs()) {
            file.mkdirs();
        }
    }

    public String getPath() {
        return poperties.getUploadRootDir();
    }

    public String getBasePath() {
        String path = poperties.getUploadRootDir();
        if (SystemUtil.isWinOs()) {
            path = poperties.getUploadWindowRoot() + poperties.getUploadRootDir();
        }

        return path;
    }

    public String getPath(FileUploadRequestDTO param) {
        return this.getBasePath()
                + SymbolConstant.SYMBOL_FORWARDSLASH
                + param.getPath()
                + SymbolConstant.SYMBOL_FORWARDSLASH
                + param.getMd5();
    }
}
