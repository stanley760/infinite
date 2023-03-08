package io.adana.infinite.common.dependencies.domain.po;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author sakura
 * @description: 分页传入参数
 * @datetime 2022-11-29 17:15
 * @version: 1.0
 */
@Getter
@Setter
public class Page implements Serializable {

    private static final long serialVersionUID = 3648895470350541439L;

    @ApiModelProperty("页码")
    private int page = 1;

    @ApiModelProperty("每页数量，默认为10条")
    private int size = 10;

    public int getOffset() {
        return size * (page - 1);
    }

    public int getLimit() {
        return size;
    }
}
