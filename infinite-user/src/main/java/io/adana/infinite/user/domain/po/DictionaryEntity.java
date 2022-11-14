package io.adana.infinite.user.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import io.adana.infinite.common.web.domain.po.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName(value = "t_menu", schema = "infinite")
public class DictionaryEntity extends BaseEntity<DictionaryEntity> {

    private String dictName;

    private String dictCode;

    private String descritption;

    private Integer sort;
}
