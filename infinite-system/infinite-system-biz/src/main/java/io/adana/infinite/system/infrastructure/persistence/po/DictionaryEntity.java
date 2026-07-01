package io.adana.infinite.system.infrastructure.persistence.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author sakura
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_menu", schema = "infinite")
@Schema(description = "数据字典")
public class DictionaryEntity extends BaseEntity<DictionaryEntity> {

    @Column("dict_name")
    @Schema(description = "字典名称")
    private String dictName;

    @Column("dict_code")
    @Schema(description = "字典编码")
    private String dictCode;

    @Column("description")
    @Schema(description = "字典描述")
    private String descritption;

    @Column("sort")
    @Schema(description = "字典排序")
    private Integer sort;
}
