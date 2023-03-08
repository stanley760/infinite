package io.adana.infinite.common.system.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.adana.infinite.common.dependencies.domain.po.BaseEntity;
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
@TableName(value = "t_menu", schema = "infinite")
@ApiModel(value = "字典实体", description = "数据字典")
public class DictionaryEntity extends BaseEntity<DictionaryEntity> {

    @TableField("dict_name")
    @ApiModelProperty("字典名称")
    private String dictName;

    @TableField("dict_code")
    @ApiModelProperty("字典编码")
    private String dictCode;

    @TableField("description")
    @ApiModelProperty("字典描述")
    private String descritption;

    @TableField("sort")
    @ApiModelProperty("字典排序")
    private Integer sort;
}
