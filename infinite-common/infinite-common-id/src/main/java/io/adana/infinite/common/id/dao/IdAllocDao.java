package io.adana.infinite.common.id.dao;

import io.adana.infinite.common.id.domain.segment.LeafAlloc;

import java.util.List;

/**
 * @author Meituan
 * @description:
 * @datetime 2023-01-06 16:54
 * @version: 1.0
 */
public interface IdAllocDao {


    /**
     * 获取全部数据列表
     *
     * @return  {@link java.util.List}
     */
    List<LeafAlloc> getAllLeafAllocs();

    /**
     * 根据标签更新 max id
     *
     * @param tag 业务标签
     * @return {@link LeafAlloc}
     */
    LeafAlloc updateMaxIdAndGetLeafAlloc(String tag);

    /**
     * 更新max id
     *
     * @param leafAlloc {@link LeafAlloc}
     * @return {@link LeafAlloc}
     */
    LeafAlloc updateMaxIdByCustomStepAndGetLeafAlloc(LeafAlloc leafAlloc);

    /**
     * 获取所有的标签
     *
     * @return {@link java.util.List}
     */
    List<String> getAllTags();
}
