package io.adana.infinite.framework.common.domain.po;

import com.mybatisflex.core.paginate.Page;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.function.Function;
import lombok.Data;

/**
 * 通用分页返回结果
 *
 * <p>作为 API 层统一的分页响应对象，与具体 ORM 框架解耦。 通过静态工厂方法 {@link #of(Page, Function)} 从 MyBatis-Flex 的 {@link
 * Page} 转换而来， 避免直接暴露基础设施层对象给前端。
 *
 * <p>设计原则：组合优于继承——不继承 {@link Page}，原因：
 *
 * <ul>
 *   <li>Page 使用 long 基本类型，PageResult 使用 Long 包装类型，类型冲突无法覆写
 *   <li>Page 属于基础设施层，继承会引入 ORM 依赖到 common 模块
 *   <li>字段命名不一致（records vs list），继承后两套命名共存
 * </ul>
 *
 * @author stanley
 */
@Data
@Schema(description = "分页返回结果")
public class PageResult<T> implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "数据列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<T> records;

    @Schema(description = "当前页码", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long pageNumber;

    @Schema(description = "每页大小", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    private Long pageSize;

    @Schema(description = "总行数", requiredMode = Schema.RequiredMode.REQUIRED, example = "100")
    private Long totalRow;

    @Schema(description = "总页数", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    private Long totalPage;

    public PageResult() {}

    public PageResult(Long totalRow) {
        this.totalRow = totalRow;
    }

    public PageResult(List<T> records, Long totalRow) {
        this.records = records;
        this.totalRow = totalRow;
    }

    public PageResult(
            List<T> records, Long pageNumber, Long pageSize, Long totalRow, Long totalPage) {
        this.records = records;
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
        this.totalRow = totalRow;
        this.totalPage = totalPage;
    }

    // ===== 静态工厂方法 =====

    public static <T> PageResult<T> empty() {
        return new PageResult<>(0L);
    }

    public static <T> PageResult<T> empty(Long totalRow) {
        return new PageResult<>(totalRow);
    }

    /**
     * 从 MyBatis-Flex {@link Page} 直接转换（类型相同，无需映射）
     *
     * @param page MyBatis-Flex 分页结果
     * @param <T> 数据类型
     * @return PageResult 实例
     */
    public static <T> PageResult<T> of(Page<T> page) {
        return new PageResult<>(
                page.getRecords(),
                page.getPageNumber(),
                page.getPageSize(),
                page.getTotalRow(),
                page.getTotalPage());
    }

    /**
     * 从 MyBatis-Flex {@link Page} 转换，同时映射数据类型
     *
     * <p>一步完成 Page → PageResult 的转换，包括数据列表的类型映射。 这是最常用的转换入口，替代 QueryHandler 中手动拼装 PageResult 的样板代码。
     *
     * <p>使用示例：
     *
     * <pre>{@code
     * Page<UserEntity> page = userMapper.findPage(query);
     * PageResult<UserResponse> result = PageResult.of(page, userConverter::toResponse);
     * }</pre>
     *
     * @param page MyBatis-Flex 分页结果
     * @param mapper 数据类型映射函数（如 Entity → Response）
     * @param <T> 目标数据类型
     * @param <S> 源数据类型
     * @return PageResult 实例
     */
    public static <T, S> PageResult<T> of(Page<S> page, Function<S, T> mapper) {
        List<T> list =
                page.getRecords() != null
                        ? page.getRecords().stream().map(mapper).toList()
                        : List.of();
        return new PageResult<>(
                list,
                page.getPageNumber(),
                page.getPageSize(),
                page.getTotalRow(),
                page.getTotalPage());
    }
}
