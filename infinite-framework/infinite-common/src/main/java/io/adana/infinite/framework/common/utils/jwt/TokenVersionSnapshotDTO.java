package io.adana.infinite.framework.common.utils.jwt;

import lombok.Data;

/**
 * 吊销版本快照（存 Redis：token:ver:{userId}:{userType}）
 *
 * <p>签发方（system）在签发时写入；校验方（网关）一次 GET 同时拿到 ver（吊销比对） 与 nickname/deptId（LoginUser.info 快照，按评审决策不进 JWT
 * claims）。
 */
@Data
public class TokenVersionSnapshotDTO {

    /** 当前 user.token_version，JWT 的 ver claim 必须与之相等 */
    private Long ver;

    /** 用户昵称快照（LoginUser.info.nickname） */
    private String nickname;

    /** 部门 ID 快照（LoginUser.info.deptId，字符串形式） */
    private String deptId;
}
