package io.adana.infinite.system.domain.model.valueobject;

/**
 * 文件信息ID值对象
 *
 * <p>封装文件信息ID，确保类型安全和业务语义
 *
 * @author stanley
 */
public class FileInfoId extends LongId {

    public FileInfoId(Long value) {
        super(value);
    }
}
