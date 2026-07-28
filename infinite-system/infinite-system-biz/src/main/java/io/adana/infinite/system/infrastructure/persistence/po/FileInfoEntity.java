package io.adana.infinite.system.infrastructure.persistence.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.po.TenantBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 文件信息实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_file_info", schema = "infinite")
public class FileInfoEntity extends TenantBaseEntity<FileInfoEntity> {

    @Column("file_name")
    private String fileName;

    @Column("file_path")
    private String filePath;

    @Column("file_size")
    private Long fileSize;

    @Column("file_ext")
    private String fileExt;

    @Column("md5")
    private String md5;

    /** 状态：{@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum} */
    @Column("status")
    private Integer status;
}
