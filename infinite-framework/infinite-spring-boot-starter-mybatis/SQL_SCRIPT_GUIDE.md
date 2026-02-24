# SQL 脚本编写指南

## 目录结构

```
your-module/
└── src/
    └── main/
        └── resources/
            └── db/
                ├── schema/          # DDL 脚本（数据定义语言）
                │   ├── 01_user_table.sql
                │   ├── 02_role_table.sql
                │   └── 03_menu_table.sql
                └── data/            # DML 脚本（数据操作语言）
                    ├── 01_init_admin_user.sql
                    └── 02_init_default_roles.sql
```

## Schema 脚本示例（DDL）

### 01_user_table.sql

```sql
-- 删除已存在的表（可选，开发环境使用）
DROP TABLE IF EXISTS `t_user`;

-- 创建用户表
CREATE TABLE IF NOT EXISTS `t_user` (
    `id` BIGINT(30) NOT NULL COMMENT '用户ID',
    `user_no` VARCHAR(30) NOT NULL COMMENT '用户编号',
    `user_name` VARCHAR(32) DEFAULT NULL COMMENT '用户名',
    `nick_name` VARCHAR(32) DEFAULT NULL COMMENT '昵称',
    `password` VARCHAR(255) DEFAULT NULL COMMENT '密码',
    `email` VARCHAR(50) DEFAULT NULL COMMENT '邮箱',
    `phone` VARCHAR(11) DEFAULT NULL COMMENT '手机号',
    `status` TINYINT(1) DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `creator_id` BIGINT DEFAULT NULL COMMENT '创建人ID',
    `creator_name` VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updater_id` BIGINT DEFAULT NULL COMMENT '更新人ID',
    `updater_name` VARCHAR(32) DEFAULT NULL COMMENT '更新人',
    `del_flag` TINYINT(1) DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_no` (`user_no`),
    KEY `idx_user_name` (`user_name`),
    KEY `idx_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';
```

### 02_role_table.sql

```sql
DROP TABLE IF EXISTS `t_role`;

CREATE TABLE IF NOT EXISTS `t_role` (
    `id` BIGINT(30) NOT NULL COMMENT '角色ID',
    `role_code` VARCHAR(30) NOT NULL COMMENT '角色编码',
    `role_name` VARCHAR(50) NOT NULL COMMENT '角色名称',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '角色描述',
    `status` TINYINT(1) DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `creator_id` BIGINT DEFAULT NULL COMMENT '创建人ID',
    `creator_name` VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updater_id` BIGINT DEFAULT NULL COMMENT '更新人ID',
    `updater_name` VARCHAR(32) DEFAULT NULL COMMENT '更新人',
    `del_flag` TINYINT(1) DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';
```

## Data 脚本示例（DML）

### 01_init_admin_user.sql

```sql
-- 插入管理员用户（使用 INSERT IGNORE 避免重复插入）
INSERT IGNORE INTO `t_user` (
    `id`, `user_no`, `user_name`, `nick_name`, `password`, 
    `email`, `status`, `creator_name`
) VALUES (
    1, 'admin', 'admin', '系统管理员', 
    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi',  -- 密码: admin123
    'admin@example.com', 1, 'system'
);
```

### 02_init_default_roles.sql

```sql
-- 插入默认角色
INSERT IGNORE INTO `t_role` (
    `id`, `role_code`, `role_name`, `description`, `status`, `creator_name`
) VALUES 
(1, 'ADMIN', '系统管理员', '拥有所有权限', 1, 'system'),
(2, 'USER', '普通用户', '基础用户权限', 1, 'system'),
(3, 'GUEST', '访客', '只读权限', 1, 'system');
```

## 最佳实践

### 1. 使用数字前缀控制执行顺序

```
01_create_base_tables.sql
02_create_relation_tables.sql
03_create_indexes.sql
04_init_system_data.sql
```

### 2. 使用幂等性语句

```sql
-- 好的做法：使用 IF NOT EXISTS
CREATE TABLE IF NOT EXISTS `t_user` (...);

-- 好的做法：使用 INSERT IGNORE
INSERT IGNORE INTO `t_user` (...) VALUES (...);

-- 好的做法：使用 ON DUPLICATE KEY UPDATE
INSERT INTO `t_user` (...) VALUES (...)
ON DUPLICATE KEY UPDATE `update_time` = NOW();
```

### 3. 添加注释

```sql
-- ============================================
-- 用户表结构定义
-- 作者: sakura
-- 日期: 2024-03-25
-- 说明: 存储系统用户基本信息
-- ============================================

CREATE TABLE IF NOT EXISTS `t_user` (
    ...
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';
```

### 4. 使用事务（可选）

```sql
START TRANSACTION;

-- 执行多个相关的 SQL 语句
INSERT INTO `t_user` (...) VALUES (...);
INSERT INTO `t_role` (...) VALUES (...);
INSERT INTO `t_user_role` (...) VALUES (...);

COMMIT;
```

### 5. 错误处理

```sql
-- 如果某个操作可能失败，添加注释说明
-- 注意：此操作在表不存在时会失败，这是预期行为
DROP TABLE IF EXISTS `t_old_table`;
```

## 环境区分

### 开发环境（application-dev.yml）

```yaml
infinite:
  mybatis:
    sql:
      enabled: true
      continue-on-error: false  # 开发环境遇到错误立即停止
```

### 测试环境（application-test.yml）

```yaml
infinite:
  mybatis:
    sql:
      enabled: true
      continue-on-error: true  # 测试环境可以容忍部分错误
```

### 生产环境（application-prod.yml）

```yaml
infinite:
  mybatis:
    sql:
      enabled: false  # 生产环境禁用自动执行
```

## 常见问题

### Q1: 如何避免重复执行？

A: 使用幂等性语句，如 `CREATE TABLE IF NOT EXISTS`、`INSERT IGNORE` 等。

### Q2: 如何控制脚本执行顺序？

A: 使用数字前缀命名文件，如 `01_xxx.sql`、`02_xxx.sql`。

### Q3: 如何在生产环境管理数据库变更？

A: 建议使用专业的数据库迁移工具，如 Flyway 或 Liquibase。

### Q4: 脚本执行失败怎么办？

A: 检查日志，根据 `continue-on-error` 配置决定是否继续执行。

### Q5: 如何跳过某些脚本？

A: 将脚本移出 `db/schema` 或 `db/data` 目录，或者修改文件扩展名。
