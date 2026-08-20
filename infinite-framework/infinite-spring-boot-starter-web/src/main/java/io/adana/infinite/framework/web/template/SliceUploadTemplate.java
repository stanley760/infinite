package io.adana.infinite.framework.web.template;

import io.adana.infinite.framework.cache.core.support.Cache;
import io.adana.infinite.framework.common.domain.consts.FileConstant;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.system.file.FileInfoCommonApi;
import io.adana.infinite.framework.common.system.file.dto.FileInfoCreateReqDTO;
import io.adana.infinite.framework.common.utils.DateUtil;
import io.adana.infinite.framework.web.domain.dto.FileUploadDTO;
import io.adana.infinite.framework.web.domain.dto.FileUploadRequestDTO;
import io.adana.infinite.framework.web.domain.enums.UploadMode;
import io.adana.infinite.framework.web.service.strategy.StrategyBizHandleService;
import io.adana.infinite.framework.web.utils.FilePathUtil;
import io.adana.infinite.framework.web.utils.FileUtil;
import io.adana.infinite.framework.web.utils.SpringContextUtil;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;

/**
 * @author ywb
 * @date 2025-02-26 11:04
 * @version 1.0
 */
@Slf4j
public abstract class SliceUploadTemplate
        implements StrategyBizHandleService<FileUploadRequestDTO, FileUploadDTO> {

    /** 上传模式（路由键），由子类构造时声明 */
    private final UploadMode mode;

    @DubboReference(version = RpcConstant.INFRABASE_VERSION, group = RpcConstant.INFRABASE_GROUP)
    protected FileInfoCommonApi fileInfoCommonApi;

    protected SliceUploadTemplate(UploadMode mode) {
        this.mode = mode;
    }

    public UploadMode getMode() {
        return mode;
    }

    public abstract boolean upload(FileUploadRequestDTO param);

    /**
     * 创建临时文件
     *
     * @param param 文件上传请求参数
     * @return 临时文件对象
     */
    protected File createTmpFile(FileUploadRequestDTO param) throws IOException {
        FilePathUtil filePathUtil = SpringContextUtil.getBean(FilePathUtil.class);
        param.setPath(FileUtil.trimDiagonal(param.getPath()));
        String fileName = param.getFile().getOriginalFilename();
        String uploadDirPath = filePathUtil.getPath(param);
        String tempFileName = fileName + "_tmp";
        File tmpDir = new File(uploadDirPath);
        File tmpFile = new File(uploadDirPath, tempFileName);
        if (!tmpDir.exists()) {

            if (!tmpDir.mkdirs()) {
                log.error("无法创建目录: {}", uploadDirPath);
                throw new IOException("创建目录失败: " + uploadDirPath);
            }
            // 检查目录是否可写
            if (!tmpDir.canWrite()) {
                log.error("目录没有写入权限: {}", uploadDirPath);
                throw new IOException("目录无写入权限: " + uploadDirPath);
            }
        }
        return tmpFile;
    }

    @Override
    public FileUploadDTO deal(FileUploadRequestDTO param) throws Exception {
        boolean isOk = this.upload(param);
        if (isOk) {
            File tmpFile = this.createTmpFile(param);
            return this.saveAndFileUploadDTO(param.getFile().getOriginalFilename(), tmpFile);
        }
        String md5 = FileUtil.getFileMd5(param.getFile());

        Map<Integer, String> map = new HashMap<>();
        map.put(param.getChunk(), md5);
        return FileUploadDTO.builder().chunkMd5Info(map).build();
    }

    /**
     * 检查并修改文件上传进度
     *
     * @param param 文件上传请求参数
     * @param uploadDirPath 上传目录路径
     * @return 是否上传完成
     */
    public boolean checkAndSetUploadProgress(FileUploadRequestDTO param, String uploadDirPath) {

        String fileName = param.getFile().getOriginalFilename();
        File confFile = new File(uploadDirPath, fileName + ".conf");
        byte isComplete = 0;
        RandomAccessFile accessConfFile = null;
        try {
            accessConfFile = new RandomAccessFile(confFile, "rw");
            // 把该分段标记为 true 表示完成
            log.info("set part {} complete", param.getChunk());
            // 创建conf文件文件长度为总分片数，每上传一个分块即向conf文件中写入一个127，那么没上传的位置就是默认0,已上传的就是Byte.MAX_VALUE 127
            accessConfFile.setLength(param.getChunks());
            accessConfFile.seek(param.getChunk());
            accessConfFile.write(Byte.MAX_VALUE);

            // completeList 检查是否全部完成,如果数组里是否全部都是127(全部分片都成功上传)
            byte[] completeList = FileUtils.readFileToByteArray(confFile);
            isComplete = Byte.MAX_VALUE;
            for (int i = 0; i < completeList.length && isComplete == Byte.MAX_VALUE; i++) {
                // 与运算, 如果有部分没有完成则 isComplete 不是 Byte.MAX_VALUE
                isComplete = (byte) (isComplete & completeList[i]);
                log.info("check part {} complete?:{}", i, completeList[i]);
            }

        } catch (IOException e) {
            log.error(e.getMessage(), e);
        } finally {
            FileUtil.close(accessConfFile);
        }
        return setUploadProgress2Redis(param, uploadDirPath, fileName, confFile, isComplete);
    }

    /** 把上传进度信息存进redis */
    @SuppressWarnings("unchecked")
    private boolean setUploadProgress2Redis(
            FileUploadRequestDTO param,
            String uploadDirPath,
            String fileName,
            File confFile,
            byte isComplete) {
        Cache<String, String> cache = SpringContextUtil.getBean("fileUploadCache", Cache.class);
        if (isComplete == Byte.MAX_VALUE) {
            cache.put(FileConstant.FILE_UPLOAD_STATUS + param.getMd5(), "true");
            cache.evict(FileConstant.FILE_MD5_KEY + param.getMd5());
            boolean delete = confFile.delete();
            log.info("delete temporary files status:{}", delete);
            return true;
        } else {
            if (StringUtils.isEmpty(cache.get(FileConstant.FILE_UPLOAD_STATUS + param.getMd5()))) {
                cache.put(FileConstant.FILE_UPLOAD_STATUS + param.getMd5(), "false");
                cache.put(
                        FileConstant.FILE_MD5_KEY + param.getMd5(),
                        uploadDirPath + SymbolConstant.SYMBOL_FORWARDSLASH + fileName + ".conf");
            }

            return false;
        }
    }

    /** 保存文件操作 */
    public FileUploadDTO saveAndFileUploadDTO(String fileName, File tmpFile) {

        FileUploadDTO fileUploadDTO = null;

        try {

            fileUploadDTO = renameFile(tmpFile, fileName);
            if (fileUploadDTO.isUploadComplete()) {
                saveFileInfoToDb(fileName, fileUploadDTO);
            }

        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        return fileUploadDTO;
    }

    /**
     * 保存文件元数据到数据库
     *
     * <p>通过 SpringContextUtil 获取 FileInfoCommandHandler Bean 并调用， 避免 web 模块对 infrabase-biz
     * 模块的编译时依赖。
     *
     * @param fileName 原始文件名
     * @param fileUploadDTO 文件上传结果
     */
    private void saveFileInfoToDb(String fileName, FileUploadDTO fileUploadDTO) {
        try {
            FileInfoCreateReqDTO reqDTO =
                    FileInfoCreateReqDTO.builder()
                            .fileName(fileName)
                            .filePath(fileUploadDTO.getPath())
                            .fileSize(fileUploadDTO.getSize())
                            .fileExt(fileUploadDTO.getFileExt())
                            .build();
            fileInfoCommonApi.createFileInfo(reqDTO);
        } catch (Exception e) {
            log.error("save file info to database failed, fileName={}", fileName, e);
        }
    }

    /**
     * 文件重命名
     *
     * @param toBeRenamed 将要修改名字的文件
     * @param toFileNewName 新的名字
     */
    private FileUploadDTO renameFile(File toBeRenamed, String toFileNewName) {
        // 检查要重命名的文件是否存在，是否是文件
        FileUploadDTO fileUploadDTO = new FileUploadDTO();
        if (!toBeRenamed.exists() || toBeRenamed.isDirectory()) {
            log.info("File does not exist: {}", toBeRenamed.getName());
            fileUploadDTO.setUploadComplete(false);
            return fileUploadDTO;
        }
        String ext = FileUtil.getExtension(toFileNewName);
        String p = toBeRenamed.getParent();
        String filePath = p + SymbolConstant.SYMBOL_FORWARDSLASH + toFileNewName;
        File newFile = new File(filePath);
        // 修改文件名
        boolean uploadFlag = toBeRenamed.renameTo(newFile);

        fileUploadDTO.setCurrentTime(DateUtil.getCurrentTimeStamp());
        fileUploadDTO.setUploadComplete(uploadFlag);
        fileUploadDTO.setPath(filePath);
        fileUploadDTO.setSize(newFile.length());
        fileUploadDTO.setFileExt(ext);
        fileUploadDTO.setFileId(toFileNewName);

        return fileUploadDTO;
    }
}
