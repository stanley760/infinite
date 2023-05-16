package io.adana.infinite.common.id.annotation;

import io.adana.infinite.common.id.enums.DistributedIdModel;

import java.lang.annotation.*;

/**
 * @author sakura
 * @date 2023-01-03 14:54
 * @description the annotation of which wired the value in the field automatically.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD})
public @interface DistributedId {

    /**
     * 指定id 生成模式, 默认为雪花算法
     *
     * @return {@link DistributedIdModel}
     */
    DistributedIdModel model() default DistributedIdModel.SNOWFLAKE;

    /**
     * 指定id前缀
     *
     * @return {@link java.lang.String}
     */
    String prefix() default "";

    /**
     * 指定id生成长度
     *
     * @return int
     */
    int length() default 32;

    /**
     * 指定生成数量
     * @return int
     */
    int count() default 1;
}
