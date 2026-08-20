package io.adana.infinite.framework.web.domain.enums;

/**
 * 分片上传策略路由键
 *
 * <p>每个枚举值对应一个 {@code SliceUploadTemplate} 实现， 由 {@code FileUploadStrategyRouter} 在构造时建立 {@code
 * EnumMap} 索引。
 *
 * @author stanley
 */
public enum UploadMode {
    /** RandomAccessFile 顺序定位写分片 */
    RANDOM_ACCESS,

    /** MappedByteBuffer 内存映射写分片 */
    MAPPED_BYTEBUFFER
}
