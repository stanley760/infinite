package io.adana.infinite.system.domain.repository;

import io.adana.infinite.framework.common.utils.jwt.TokenVersionSnapshotDTO;
import java.util.Optional;

/**
 * 令牌版本快照仓储（Redis：token:ver:{userId}:{userType}）
 *
 * <p>签发/吊销时写入；校验方（网关）一次 GET 同时拿到 ver（吊销比对）与 nickname/deptId （LoginUser.info 快照）。写入失败不阻断主流程（校验方对
 * miss/异常均 fail-open）。
 *
 * @author stanley
 */
public interface TokenVersionSnapshotRepository {

    /** 写入快照（全量覆盖） */
    void save(Long userId, Integer userType, TokenVersionSnapshotDTO snapshot);

    /** 读取快照（不存在返回 empty） */
    Optional<TokenVersionSnapshotDTO> find(Long userId, Integer userType);
}
