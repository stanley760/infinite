package io.adana.infinite.system.domain.model.valueobject;

import java.io.Serializable;
import lombok.Data;

/**
 * 岗位值对象（简化版）
 *
 * <p>用于用户聚合内引用岗位信息
 *
 * @author stanley
 */
@Data
public class Post implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Long postId;
    private final String postName;

    public Post(Long postId, String postName) {
        this.postId = postId;
        this.postName = postName;
    }
}
