package io.adana.infinite.user.domain.vo;

import io.adana.infinite.user.domain.po.PermissionPO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author ywb
 * @description: TODO
 * @datetime 2022-11-07 15:36
 * @version: 1.0
 */
@Data
public class RoleVO implements Serializable {

    private List<PermissionPO> permissions;
}
