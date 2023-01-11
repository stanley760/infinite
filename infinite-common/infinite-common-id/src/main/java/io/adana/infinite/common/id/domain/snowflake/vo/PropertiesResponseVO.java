package io.adana.infinite.common.id.domain.snowflake.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author sakura
 * @description: 组装
 * @datetime 2023-01-11 9:33
 * @version: 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("加载zk配置初始化返回对象")
public class PropertiesResponseVO {

    @ApiModelProperty("默认初始化时间戳")
    private Long twepoch;

    @ApiModelProperty("工作机器id")
    private Long workerId;
}
