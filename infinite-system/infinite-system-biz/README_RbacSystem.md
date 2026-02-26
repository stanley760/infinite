# Infinite RBAC 系统设计文档

## 概述

Infinite RBAC（基于角色的访问控制）系统是一个完整的权限管理解决方案，参考了 yudao-cloud 项目的最佳实践，并结合 infinite-system 项目的 DDD 架构进行了设计和实现。

## 核心特性

1. **完整的 RBAC 模型**
   - 用户（User）、角色（Role）、权限（Permission）、菜单（Menu）四大核心实体
   - 支持多对多关联关系
   - 支持角色层级和权限继承

2. **多维度权限控制**
   - 接口级权限控制（后端 API 访问）
   - 菜单级权限控制（前端路由访问）
   - 按钮级权限控制（前端操作按钮）
   - 数据权限控制（数据可见范围）
   - 字段级权限控制（字段可见性和编辑权限）

3. **数据权限机制**
   - 本人可见
   - 本部门及以下数据
   - 本部门数据
   - 自定义数据
   - 所有数据

4. **安全框架集成**
   - Spring Security 集成
   - JWT Token 认证
   - 自定义权限表达式
   - 灵活的白名单配置

## 架构设计

### 领域模型

```
User (聚合根)
├── UserRole (实体)
├── UserDepartment (实体)
└── [值对象：UserId, Username, Password, Email, Phone, Avatar]

Role (聚合根)
├── RoleMenu (实体)
├── RolePermission (实体)
└── [值对象：RoleId]

Menu (聚合根)
├── Menu (子菜单，支持树形结构)
└── [值对象：MenuId]

.

Permission (实体)
└── [值对象：PermissionId]
```

### 实体类

- **UserEntity**: 用户实体，扩展自 BaseEntity
- **RoleEntity**: 角色实体，支持数据权限和层级
- **MenuEntity**: 菜单实体，支持树形结构
- **PermissionEntity**: 权限实体，支持多种权限类型

### 关联表

- **UserRoleEntity**: 用户-角色关联表
- **RoleMenuEntity**: 角色-菜单关联表
- **RolePermissionEntity**: 角色-权限关联表
- **UserDeptEntity**: 用户-部门关联表
- **RoleDeptEntity**: 角色-部门关联表（用于自定义数据权限）

## 数据库表结构



### t_role（角色表）

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | bigint | 角色ID |
| role_code | varchar(50) | 角色编码 |
| role_name | varchar(100) | 角色名称 |
| status | tinyint | 角色状态：0-禁用，1-启用 |
| data_scope | tinyint | 数据范围：0-本人可见，1-本部门及以下数据，2-本部门数据，3-自定义数据，4-所有数据 |
| sort | int | 角色排序 |
| description | varchar(500) | 角色描述 |
| is_system | tinyint | 是否系统角色：0-否，1-是 |
| parent_id | bigint | 父角色ID，用于角色层级和权限继承 |
| level | int | 角色层级 |

### t_menu（菜单表）

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | bigint | 菜单ID |
| menu_name | varchar(100) | 菜单名称 |
| parent_id | bigint | 父级菜单ID（一级菜单的ID为0） |
| parent_name | varchar(100) | 父级菜单名称 |
| sort | int | 菜单排序 |
| url | varchar(500) | 菜单路径（前端路由路径） |
| route_name | varchar(100) | 菜单路由名称 |
| component | varchar(500) | 组件路径 |
| perms | varchar(500) | 授权标识（多个使用英文逗号分隔） |
| type | tinyint | 菜单类型：0-目录，1-菜单，2-按钮 |
| icon | varchar(100) | 菜单图标 |
| visible | tinyint | 是否可见：0-隐藏，1-显示 |
| is_cache | tinyint | 是否缓存：0-不缓存，1-缓存 |
| is_frame | tinyint | 是否外链：0-否，1-是 |
| link | varchar(500) | 外链地址 |
| status | tinyint | 菜单状态：0-停用，1-正常 |

### t_permission（权限表）

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | bigint | 权限ID |
| permission_code | varchar(100) | 权限编码，如：user:add, user:delete |
| permission_name | varchar(100) | 权限名称 |
| permission_type | tinyint | 权限类型：0-接口权限，1-菜单权限，2-按钮权限，3-数据权限，4-字段权限 |
| description | varchar(500) | 权限描述 |
| module | varchar(50) | 所属模块 |
| resource_path | varchar(500) | 资源路径，如：/api/v1/users/** |
| http_method | varchar(100) | HTTP方法，如：GET, POST, PUT, DELETE |
| menu_id | bigint | 菜单ID，如果是菜单或按钮权限 |
| sort | int | 排序 |
| is_system | tinyint | 是否系统权限（系统权限不可删除） |
| parent_id | bigint | 父级权限ID |

## 使用说明

### 1. 初始化数据库

执行 SQL 脚本创建表结构并初始化数据：

```bash
mysql -u root -p < rbac_tables.sql
mysql -u root -p < rbac_init_data.sql
```

### 2. 配置安全属性

在 `application.yml` 中配置安全相关属性：

```yaml
infinite:
  security:
    secret: your-secret-key-here
    expiration: 7200  # token过期时间（秒）
    header-name: Authorization
    token-prefix: "Bearer "
    enabled: true
    jwt-enabled: true
    permission-enabled: true
    data-permission-enabled: true
    white-list:
      - /api/v1/auth/login
      - /api/v1/auth/logout
      - /api/v1/auth/refresh
```

### 3. 使用权限注解

在 Controller 方法上使用权限注解：

```java
@RestController
@RequestMapping("/api/v1/system/users")
@RequiredArgsConstructor
public class UserController {

    @GetMapping
    @HasPermission({"system:user:list"})
    public UserPageResponse queryUserPage(UserPageQuery query) {
        // ...
    }

    @PostMapping
    @HasPermission({"system:user:add"})
    public UserResponse createUser(@RequestBody UserCreateCommand command) {
        // ...
    }

    @PutMapping("/{id}")
    @HasPermission({"system:user:update"})
    public UserResponse updateUser(@PathVariable Long id,
                                     @RequestBody UserUpdateCommand command) {
        // ...
    }

    @DeleteMapping("/{id}")
    @HasPermission({"system:user:delete"})
    public void deleteUser(@PathVariable Long id) {
        // ...
    }
}
```

### 4. 使用角色注解

```java
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    @GetMapping
    @HasRole({"ADMIN", "SUPER_ADMIN"})
    public AdminDataResponse getAdminData() {
        // ...
    }
}
```

### 5. 获取当前用户信息

```java
@RestController
@RequiredArgsConstructor
public class UserController {

    @GetMapping("/current")
    public UserResponse getCurrentUser() {
        Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();
        Long userId = (Long) authentication.getPrincipal();
        // ...
    }
}
```

### 6. 权限校验

```java
@Service
@RequiredArgsConstructor
public class UserDomainService {

    private final PermissionDomainService permissionDomainService;

    public void someBusinessMethod(UserId userId) {
        // 校验权限
        permissionDomainService.checkPermission(userId, "system:user:delete");

        // 或者
        boolean hasPermission =
            permissionDomainService.hasPermission(userId, "system:user:delete");

        // 执行业务逻辑
    }
}
```

## 扩展点

### 1. 自定义权限表达式处理器

继承 `PermissionExpressionHandler` 并实现自定义权限校验逻辑：

```java
public class CustomPermissionExpressionHandler extends PermissionExpressionHandler {

    public boolean hasCustomPermission(String permission) {
        // 自定义权限校验逻辑
        return true;
    }
}
```

### 2. 自定义数据权限过滤器

实现 `DataPermissionInterceptor` 接口：

```java
@Component
public class CustomDataPermissionInterceptor implements DataPermissionInterceptor {

    @Override
    public void beforeQuery(InterceptorContext context) {
        // 在查询前注入数据权限条件
    }

    @Override
    public void afterQuery(InterceptorContext context) {
        // 查询后处理
    }
}
```

### 3. 自定义认证过滤器

继承 `OncePerRequestFilter` 并实现自定义认证逻辑：

```java
@Component
public class CustomAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                   HttpServletResponse response,
                                   FilterChain filterChain) {
        // 自定义认证逻辑
    }
}
```

## 最佳实践

1. **权限编码规范**
   - 使用模块:操作格式，如 `system:user:add`
   - 避免过于宽泛的权限，保持细粒度
   - 权限编码与接口路径、菜单权限保持一致

2. **角色设计原则**
   - 角色应该代表业务角色，而非技术角色
   - 支持角色层级，避免过度继承
   - 系统角色（is_system=1）不可删除

3. **菜单设计原则**
   - 菜单树深度不宜过深（建议不超过 3 层）
   - 目录类型菜单不应有路由
   - 按钮类型菜单必须有权限标识

4. **数据权限设计**
   - 根据业务需求选择合适的数据范围
   - 自定义数据范围需谨慎使用，避免性能问题
   - 定期审查数据权限配置

## 常见问题

### Q: 如何处理循环依赖？

A: 在设置父角色或父菜单时，需要检查是否会形成循环依赖。系统会在设置时进行检测并抛出异常。

### Q: 如何优化权限查询性能？

A: 建议在登录时加载用户所有权限并缓存到 JWT Token 中，后续权限校验直接从 Token 中读取，无需查询数据库。

### Q: 数据权限如何实现？

A: 数据权限通过 MyBatis 拦截器实现，在执行 SQL 查询前自动注入数据权限条件。具体实现可参考 `DataPermissionInterceptor` 接口。

### Q: 如何支持多租户？

A: 在现有基础上，为所有表添加 `tenant_id` 字段，并在查询时自动注入租户条件。建议实现 `TenantInterceptor` 接口。

## 技术栈

- **Spring Boot**: 应用框架
- **Spring Security**: 安全框架
- **JWT**: Token 认证
- **MyBatis-Flex**: ORM 框架
- **Lombok**: 简化代码
- **Swagger**: API 文档

## 版本历史

- **v1.0.0** (2024-02-26)
  - 初始版本
  - 实现核心 RBAC 功能
  - 集成 Spring Security 和 JWT
  - 支持数据权限和多维度权限控制

## 贡献指南

欢迎提交 Issue 和 Pull Request 来完善 RBAC 系统。在提交代码前，请确保：

1. 代码符合项目编码规范
2. 添加必要的单元测试
3. 更新相关文档
4. 通过所有检查（Checkstyle, PMD, SpotBugs）

## 许可证

本项目遵循 Apache License 2.0 许可证。
