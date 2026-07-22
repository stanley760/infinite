package io.adana.infinite.system.application.command.menu;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.system.domain.model.aggregate.Menu;
import io.adana.infinite.system.domain.model.valueobject.MenuId;
import io.adana.infinite.system.domain.repository.MenuRepository;
import io.adana.infinite.system.dto.enums.MenuTypeEnum;
import io.vavr.control.Try;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 命令端 — 菜单写操作
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MenuCommandHandler {

    private final MenuRepository menuRepository;
    private final DistributedIdApi distributedIdApi;

    public Long handleCreate(MenuCreateCommand command) {
        Long menuId = generateId("system_menu_id");
        MenuTypeEnum type =
                command.getType() != null
                        ? MenuTypeEnum.fromCode(command.getType())
                        : MenuTypeEnum.MENU;
        Menu menu =
                Menu.create(
                        new MenuId(menuId),
                        command.getName(),
                        command.getParentId(),
                        type,
                        command.getOperatorId(),
                        command.getOperatorName());
        menu.setPermission(command.getPermission());
        menu.setSort(command.getSort());
        menu.setPath(command.getPath());
        menu.setIcon(command.getIcon());
        menu.setComponent(command.getComponent());
        menu.setComponentName(command.getComponentName());
        menuRepository.save(menu);
        log.info("[handleCreate] menuId={}, name={}", menuId, command.getName());
        return menuId;
    }

    public void handleUpdate(MenuUpdateCommand command) {
        Menu menu = menuRepository.findOrThrow(new MenuId(command.getMenuId()));
        menu.updateBasicInfo(
                command.getName(),
                command.getPermission(),
                command.getSort(),
                command.getPath(),
                command.getIcon(),
                command.getComponent(),
                command.getComponentName());
        if (command.getStatus() != null) menu.changeStatus(command.getStatus());
        if (command.getVisible() != null) menu.changeVisibility(command.getVisible());
        menuRepository.save(menu);
    }

    public void handleDelete(Long menuId) {
        Menu menu = menuRepository.findOrThrow(new MenuId(menuId));
        menu.delete(0L, "system");
        menuRepository.save(menu);
    }

    public void handleBatchDelete(java.util.List<Long> menuIds) {
        for (Long menuId : menuIds) {
            menuRepository
                    .findById(new MenuId(menuId))
                    .ifPresent(
                            menu -> {
                                menu.delete(0L, "system");
                                menuRepository.save(menu);
                            });
        }
    }

    private Long generateId(String bizTag) {
        return Try.of(() -> distributedIdApi.getNextId(bizTag))
                .map(BaseResponse::getData)
                .map(Long::valueOf)
                .getOrElseThrow(e -> new ServerException("生成分布式ID服务发生异常错误", e));
    }
}
