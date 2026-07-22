package io.adana.infinite.system.domain.model.valueobject;

/**
 * 岗位ID值对象
 *
 * <p>封装岗位ID，确保类型安全和业务语义
 *
 * @author stanley
 */
public class PostId extends LongId {

    public PostId(Long value) {
        super(value);
    }
}
