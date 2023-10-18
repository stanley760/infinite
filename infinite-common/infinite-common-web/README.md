# infinite-common-web 使用指南
# todo 
 1. 封装resilience4j的熔断器、限流器、重试机制
 1.1 初步实现resilience4j 注解即可使用默认配置对应的特性
 2. 幂等性注解式


# api使用手册

### 1.引入依赖包
```
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-common-web</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### 2. api调用方法

#### 2.1 annotation
##### @Mobile 手机类型参数校验

```java
public class BaseUser{
    @Mobile(message = "输入正确手机号码")
    private String telPhone;
}
```
具体实现原理查看源码MobileValidator
##### @RateLimit 限流接口

###### TODO

#### 2.2 AbstractApplicationContextInitializer 初始化启动器

详细例子查看registercenter,使用范围为各类中间件封装


#### 2.3 BaseEntity 标准基类

```java
public class UserEntity extends BaseEntity<UserEntity> {
    // 只需继承BaseEntity即可
}
```

#### 2.4 自定义id生成器

```java
import com.baomidou.mybatisplus.annotation.TableId;

public class User {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
}

```

#### 2.5 自定义模板sql方法注入器

```
DefinedSqlInjector
```

```java
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public class UserMapper extends BaseMapper<UserEntity> {
    int insertBatch(@Param("list")List<UserEntity> records);
}

```