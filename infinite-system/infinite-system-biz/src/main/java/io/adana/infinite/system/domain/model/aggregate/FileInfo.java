package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.system.domain.model.valueobject.FileInfoId;
import lombok.Getter;

/**
 * 文件信息聚合根
 *
 * <p>文件上传完成后，将文件元数据（名称、路径、大小、扩展名、MD5）持久化到数据库。
 *
 * @author stanley
 */
@Getter
public class FileInfo extends AggregateRoot {

    // ===== 标识 =====
    private FileInfoId fileInfoId;

    // ===== 基本属性 =====
    private String fileName;
    private String filePath;
    private long fileSize;
    private String fileExt;
    private String md5;

    // ===== 构造 =====

    private FileInfo(String fileName, String filePath, long fileSize, String fileExt, String md5) {
        super();
        this.fileName = fileName;
        this.filePath = filePath;
        this.fileSize = fileSize;
        this.fileExt = fileExt;
        this.md5 = md5;
    }

    // ===== 工厂方法 =====

    /**
     * 创建文件信息
     *
     * @param fileName 原始文件名
     * @param filePath 存储路径
     * @param fileSize 文件大小(字节)
     * @param fileExt 文件扩展名
     * @param md5 文件MD5
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 文件信息聚合根
     */
    public static FileInfo create(
            String fileName,
            String filePath,
            long fileSize,
            String fileExt,
            String md5,
            Long creatorId,
            String creatorName) {
        FileInfo fileInfo = new FileInfo(fileName, filePath, fileSize, fileExt, md5);
        fileInfo.initCreator(creatorId, creatorName);
        return fileInfo;
    }

    /**
     * 回填文件信息ID
     *
     * <p>仅在持久化层 insert 成功后调用，将 MyBatis-Flex 自动生成的 ID 回填到聚合根。 重复调用会抛出异常，防止误用。
     *
     * @param fileInfoId 文件信息ID
     */
    public void assignId(FileInfoId fileInfoId) {
        if (this.fileInfoId != null) {
            throw new IllegalStateException("FileInfoId already assigned");
        }
        this.fileInfoId = fileInfoId;
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    public FileInfo setFileSize(long fileSize) {
        this.fileSize = fileSize;
        return this;
    }

    public FileInfo setFileExt(String fileExt) {
        this.fileExt = fileExt;
        return this;
    }

    public FileInfo setMd5(String md5) {
        this.md5 = md5;
        return this;
    }

    public FileInfo setStatus(Integer status) {
        this.status = status;
        return this;
    }
}
