package io.adana.infinite.infrabase.biz.domain.model.valueobject;

import io.adana.infinite.framework.web.domain.valueobject.LongId;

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
