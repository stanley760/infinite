# infinite-web 使用指南
# todo 
 1. 封装resilience4j的熔断器、限流器、重试机制
 1.1 初步实现resilience4j 注解即可使用默认配置对应的特性


# api使用手册

### 1.引入依赖包
```
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-web</artifactId>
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


#### 2.2 AbstractApplicationContextInitializer 初始化启动器

详细例子查看registercenter,使用范围为各类中间件封装

