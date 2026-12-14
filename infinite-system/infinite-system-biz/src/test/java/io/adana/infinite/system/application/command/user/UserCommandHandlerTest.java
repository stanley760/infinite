package io.adana.infinite.system.application.command.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import io.adana.infinite.framework.common.domain.enums.UserTypeEnum;
import io.adana.infinite.framework.data.permission.context.DataPermissionContextHolder;
import io.adana.infinite.system.application.command.dept.query.DeptQueryHandler;
import io.adana.infinite.system.application.command.post.query.PostQueryHandler;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.service.OAuth2TokenDomainService;
import io.adana.infinite.system.domain.service.UserDomainService;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

/** 踢用户下线：吊销该用户的全部令牌 */
class UserCommandHandlerTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final OAuth2TokenDomainService tokenDomainService =
            mock(OAuth2TokenDomainService.class);
    private final UserCommandHandler handler =
            new UserCommandHandler(
                    mock(UserDomainService.class),
                    userRepository,
                    mock(TenantQueryHandler.class),
                    mock(DeptQueryHandler.class),
                    mock(PostQueryHandler.class),
                    tokenDomainService);

    @Test
    void handleKick_revokesAllTokensOfUser() {
        // findOrThrow 是仓储接口的默认方法，需让 mock 走真实实现
        doCallRealMethod().when(userRepository).findOrThrow(new UserId(5L));
        when(userRepository.findById(new UserId(5L))).thenReturn(Optional.of(mock(User.class)));

        assertTrue(handler.handleKick(5L));

        verify(tokenDomainService).removeAccessToken(5L, UserTypeEnum.ADMIN.getValue());
    }

    @Test
    void handleKick_rejectsUnknownUserWithoutRevoking() {
        // 用户按当前租户查询：其他租户或不存在的用户编号视为不存在
        doCallRealMethod().when(userRepository).findOrThrow(new UserId(9L));
        when(userRepository.findById(new UserId(9L))).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> handler.handleKick(9L));

        verifyNoInteractions(tokenDomainService);
    }

    @Test
    void handleKick_runsWithDataPermissionIgnored() {
        AtomicBoolean ignoredDuringKick = new AtomicBoolean(false);
        doCallRealMethod().when(userRepository).findOrThrow(any(UserId.class));
        when(userRepository.findById(any(UserId.class)))
                .thenAnswer(
                        inv -> {
                            // 吊销过程中读取用户，不能受操作者的部门数据权限影响
                            ignoredDuringKick.set(DataPermissionContextHolder.isDisabled());
                            return Optional.of(mock(User.class));
                        });

        handler.handleKick(5L);

        assertTrue(ignoredDuringKick.get());
        // 执行结束后恢复，不影响后续请求
        assertFalse(DataPermissionContextHolder.isDisabled());
    }
}
