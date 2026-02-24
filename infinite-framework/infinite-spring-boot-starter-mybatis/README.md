# Infinite Spring Boot Starter MyBatis

MyBatis-Flex 增强模块，集成了 infinite-spring-boot-starter-id 的分布式 ID 生成功能。

## 功能特性

- 自动注册自定义 ID 生成器到 MyBatis-Flex
- 支持使用 `@Id` 注解自动生成分布式 ID
- 与 infinite-spring-boot-starter-id 模块无缝集成
- 根据实体类的 `@Table` 注解自动识别表名，为不同表生成独立的 ID 序列
- 支持应用启动时自动执行 SQL 脚本（DDL 和 DML）

## 使用方式

### 1. 添加依赖

在 `pom.xml` 中添加依赖：

```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-mybatis</artifactId>
</dependency>
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-id</artifactId>
</dependency>
```

### 2. 在实体类中使用

```java
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.keygen.KeyType;

@Table("user")
public class User {
    
    // 使用自定义的分布式 ID 生成器
    @Id(keyType = KeyType.Generator, value = "definedId")
    private Long id;
    
    private String username;
    private String email;
    
    // getters and setters...
}
```

### 3. 或者继承 BaseEntity

如果你的实体类继承了 `BaseEntity`，ID 字段已经配置好了：

```java
import io.adana.infinite.framework.web.domain.BaseEntity;
import com.mybatisflex.annotation.Table;

@Table("user")
public class User extends BaseEntity<User> {
    
    private String username;
    private String email;
    
    // id 字段已在 BaseEntity 中定义
    // getters and setters...
}
```

### 4. 使用 Mapper 进行插入

```java
@Autowired
private UserMapper userMapper;

public void createUser() {
    User user = new User();
    user.setUsername("test");
    user.setEmail("test@example.com");
    
    // 插入时会自动生成分布式 ID
    // ID 生成器会根据 @Table 注解中的表名（如 "user"）作为 key 生成 ID
    userMapper.insert(user);
    
    // 插入后可以获取生成的 ID
    Long generatedId = user.getId();
    System.out.println("Generated ID: " + generatedId);
}
```

## ID 生成策略

### 表名作为 ID Key

ID 生成器会自动从实体类的 `@Table` 注解中提取表名作为 ID 生成的 key：

```java
@Table("t_user")  // 使用 "t_user" 作为 ID 生成的 key
public class User extends BaseEntity<User> {
    private String username;
}

@Table("t_order")  // 使用 "t_order" 作为 ID 生成的 key
public class Order extends BaseEntity<Order> {
    private String orderNo;
}
```

这样可以确保不同的表使用独立的 ID 序列，避免 ID 冲突。

### 默认 Key

如果实体类没有 `@Table` 注解或表名为空，则使用默认的 key（`WebConstant.ID_KEY = "web"`）。

## 配置说明

### ID 生成器名称

默认注册的 ID 生成器名称为 `definedId`，在 `@Id` 注解中通过 `value` 属性引用：

```java
@Id(keyType = KeyType.Generator, value = "definedId")
private Long id;
```

### 自定义配置

如果需要自定义 MyBatis-Flex 的其他配置，可以实现 `MyBatisFlexCustomizer` 接口：

```java
@Configuration
public class CustomMybatisFlexConfig implements MyBatisFlexCustomizer {
    
    @Override
    public void customize(FlexGlobalConfig globalConfig) {
        // 自定义配置
        // 例如：配置逻辑删除、乐观锁等
    }
}
```

## 技术实现

本模块通过以下方式实现自动配置：

1. `MybatisFlexIdGeneratorConfig` - 实现 `MyBatisFlexCustomizer` 接口，在 Spring 容器启动后注册 ID 生成器
2. `DefinedIdGenerator` - 实现 `IKeyGenerator` 接口，调用 `DistributedIdApi` 生成分布式 ID
3. Spring Boot 自动配置 - 通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 自动加载配置类

## 注意事项

1. 确保已正确配置 `infinite-spring-boot-starter-id` 模块
2. ID 字段类型建议使用 `Long` 或 `String`
3. 如果使用 `BaseEntity`，无需在子类中重复定义 ID 字段
4. ID 生成依赖于 `DistributedIdApi` Bean，确保该 Bean 已正确注册

## SQL 脚本自动执行

### 核心特性

- ✅ **只执行一次**: 脚本只在第一次启动时执行，后续启动自动跳过
- ✅ **不清空数据**: 不会删除或清空已有的数据
- ✅ **版本控制**: 通过数据库表记录已执行的脚本
- ✅ **内容检测**: 自动检测脚本内容是否被修改
- ✅ **执行历史**: 记录每个脚本的执行时间、耗时和状态

### 工作原理

1. 首次启动时，自动创建 `infinite_sql_script_history` 表
2. 执行 SQL 脚本前，检查该脚本是否已执行过
3. 如果已执行，跳过该脚本（不会清空表或重复执行）
4. 如果未执行，执行脚本并记录到历史表
5. 后续启动时，所有已执行的脚本都会被跳过

### 启用 SQL 脚本自动执行

在 `application.yml` 或 `application-dev.yml` 中添加配置：

```yaml
infinite:
  mybatis:
    sql:
      enabled: true  # 启用 SQL 脚本自动执行
      continue-on-error: false  # 遇到错误是否继续
      encoding: UTF-8  # SQL 文件编码
```

### 目录结构规范

将 SQL 脚本放在各个模块的 resources 目录下：

```
your-module/
└── src/
    └── main/
        └── resources/
            └── db/
                ├── schema/          # DDL 脚本（建表语句）
                │   ├── 01_user.sql
                │   ├── 02_role.sql
                │   └── 03_menu.sql
                └── data/            # DML 脚本（初始化数据）
                    ├── 01_init_user.sql
                    └── 02_init_role.sql
```

### 执行顺序

1. 先执行所有模块的 `db/schema/**/*.sql`（DDL 脚本）
2. 再执行所有模块的 `db/data/**/*.sql`（DML 脚本）
3. 同一目录下的脚本按文件名字母顺序执行

建议使用数字前缀命名文件以控制执行顺序，例如：
- `01_create_user_table.sql`
- `02_create_role_table.sql`
- `03_create_menu_table.sql`

### 配置选项

```yaml
infinite:
  mybatis:
    sql:
      # 是否启用（默认 false）
      enabled: true
      
      # 遇到错误是否继续（默认 false）
      continue-on-error: false
      
      # 是否允许重新执行已修改的脚本（默认 false）
      # true: 如果脚本内容变化，会重新执行
      # false: 如果脚本内容变化，会报错并跳过
      allow-modified: false
      
      # SQL 文件编码（默认 UTF-8）
      encoding: UTF-8
      
      # SQL 语句分隔符（默认 ;）
      separator: ;
      
      # Schema 脚本位置（可配置多个）
      schema-locations:
        - classpath*:db/schema/**/*.sql
        - classpath*:sql/ddl/**/*.sql
      
      # Data 脚本位置（可配置多个）
      data-locations:
        - classpath*:db/data/**/*.sql
        - classpath*:sql/dml/**/*.sql
```

### 执行历史表

系统会自动创建 `infinite_sql_script_history` 表来记录脚本执行历史：

```sql
CREATE TABLE `infinite_sql_script_history` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `script_name` VARCHAR(255) NOT NULL COMMENT '脚本文件名',
    `script_path` VARCHAR(500) NOT NULL COMMENT '脚本路径',
    `script_type` VARCHAR(20) NOT NULL COMMENT '脚本类型：SCHEMA/DATA',
    `checksum` VARCHAR(64) NOT NULL COMMENT '脚本内容校验和(MD5)',
    `executed_time` DATETIME NOT NULL COMMENT '执行时间',
    `execution_time_ms` BIGINT NOT NULL COMMENT '执行耗时(毫秒)',
    `success` TINYINT(1) NOT NULL COMMENT '是否成功：0-失败，1-成功',
    `error_message` TEXT COMMENT '错误信息',
    UNIQUE KEY `uk_script_name` (`script_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

查看已执行的脚本：

```sql
SELECT script_name, script_type, executed_time, execution_time_ms, success
FROM infinite_sql_script_history
ORDER BY executed_time DESC;
```

### 使用场景

1. **开发环境**: 启用自动执行，快速初始化数据库
2. **测试环境**: 启用自动执行，确保测试数据一致性
3. **生产环境**: 建议禁用，使用专业的数据库迁移工具（如 Flyway、Liquibase）

### 常见问题

#### Q1: 脚本会重复执行吗？

A: 不会。每个脚本只会执行一次，系统会记录已执行的脚本。后续启动时会自动跳过已执行的脚本。

#### Q2: 会清空已有数据吗？

A: 不会。系统只执行未执行过的脚本，不会清空或删除已有数据。建议在脚本中使用 `CREATE TABLE IF NOT EXISTS` 和 `INSERT IGNORE` 等幂等语句。

#### Q3: 如果修改了已执行的脚本怎么办？

A: 默认情况下，系统会检测到脚本内容变化并报错。如果需要重新执行修改后的脚本，设置 `allow-modified: true`。

#### Q4: 如何查看哪些脚本已执行？

A: 查询 `infinite_sql_script_history` 表：

```sql
SELECT * FROM infinite_sql_script_history WHERE success = 1;
```

#### Q5: 如何强制重新执行某个脚本？

A: 从历史表中删除该脚本的记录：

```sql
DELETE FROM infinite_sql_script_history WHERE script_name = '01_user_table.sql';
```

然后重启应用，该脚本会重新执行。

#### Q6: 生产环境可以使用吗？

A: 不建议。生产环境建议使用专业的数据库版本管理工具（如 Flyway、Liquibase），它们提供更完善的版本控制、回滚等功能。

### 注意事项

1. SQL 脚本应该是幂等的（可重复执行），建议使用 `CREATE TABLE IF NOT EXISTS`
2. 生产环境建议禁用此功能，使用专业的数据库版本管理工具
3. 脚本执行失败时，根据 `continue-on-error` 配置决定是否继续
4. 使用 `classpath*:` 前缀可以扫描所有 jar 包中的 SQL 脚本

## 相关模块

- [infinite-spring-boot-starter-id](../infinite-spring-boot-starter-id/README.md) - 分布式 ID 生成模块
- [infinite-spring-boot-starter-web](../infinite-spring-boot-starter-web/README.md) - Web 基础模块
