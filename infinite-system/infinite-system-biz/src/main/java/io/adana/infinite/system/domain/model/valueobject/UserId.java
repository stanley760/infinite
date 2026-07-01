package io.adana.infinite.system.domain.model.valueobject;

/**
 * 用户ID值对象
 *
 * <p>用户唯一标识，由分布式ID生成器生成，不可变
 *
 * @author stanley
 */
public class UserId extends LongId {

    public UserId(Long value) {
        super(value);
    }
}
