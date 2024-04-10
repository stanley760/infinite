package io.adana.infinite.system.domain.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value = "字典实体", description = "数据字典")
public class DictionaryEntity extends BaseEntity<DictionaryEntity> {

    @Column("dict_name")
    @ApiModelProperty("字典名称")
    private String dictName;

    @Column("dict_code")
    @ApiModelProperty("字典编码")
    private String dictCode;

    @Column("description")
    @ApiModelProperty("字典描述")
    private String descritption;

    @Column("sort")
    @ApiModelProperty("字典排序")
    private Integer sort;
}
