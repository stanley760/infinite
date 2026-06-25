# Getting Started
### TODO
*[ ] 1.service's name which about sys-user that is developed firstly
    -- token,findUserInfo,etc

*[ ] 2.gateway interface.

*[ ] 3.security framework.

*[ ] 4.dubbo-cloud framework and call some service methods.

*[ ] 5.add cache in system which can call in anywhere.
### Reference Documentation
For further reference, please consider the following sections:

<p>
  <a href="https://github.com/feross/standard">
    <img src="https://img.shields.io/badge/code%20style-standard-green.svg?style=flat-square" alt="standard code">
  </a>
  <a href="https://github.com/xiaozhu188/electron-vue-cloud-music/blob/master/LICENSE">
      <img src="https://img.shields.io/github/license/xiaozhu188/electron-vue-cloud-music.svg" alt="license">
  </a>
  <a href="https://github.com/xiaozhu188/electron-vue-cloud-music/releases">
    <img src="https://img.shields.io/github/v/release/xiaozhu188/electron-vue-cloud-music.svg?style=flat-square" alt="release">
  </a>
  <a href="https://github.com/xiaozhu188/electron-vue-cloud-music/releases/latest">
    <img src="https://img.shields.io/github/downloads/xiaozhu188/electron-vue-cloud-music/total.svg?style=flat-square" alt="">
  </a>
  <a href="https://travis-ci.org/xiaozhu188/electron-vue-cloud-music/builds">
    <img src="https://www.travis-ci.org/xiaozhu188/electron-vue-cloud-music.svg?branch=master" alt="travis">
  </a>
</p>

* [Official Apache Maven documentation](https://maven.apache.org/guides/index.html)
* [Spring Boot Maven Plugin Reference Guide](https://docs.spring.io/spring-boot/docs/2.2.9.RELEASE/maven-plugin/)
* [Spring Configuration Processor](https://docs.spring.io/spring-boot/docs/2.3.2.RELEASE/reference/htmlsingle/#configuration-metadata-annotation-processor)
* [Sentinel](https://spring-cloud-alibaba-group.github.io/github-pages/hoxton/en-us/index.html#_spring_cloud_alibaba_sentinel)
* [Spring Security](https://docs.spring.io/spring-boot/docs/2.3.2.RELEASE/reference/htmlsingle/#boot-features-security)
* [Spring Boot Actuator](https://docs.spring.io/spring-boot/docs/2.3.2.RELEASE/reference/htmlsingle/#production-ready)
* [Spring Web](https://docs.spring.io/spring-boot/docs/2.3.2.RELEASE/reference/htmlsingle/#boot-features-developing-web-applications)
* [Nacos Service Discovery](https://spring-cloud-alibaba-group.github.io/github-pages/hoxton/en-us/index.html#_spring_cloud_alibaba_nacos_discovery)
* [Nacos Configuration](https://spring-cloud-alibaba-group.github.io/github-pages/hoxton/en-us/index.html#_spring_cloud_alibaba_nacos_config)
* [Spring Boot DevTools](https://docs.spring.io/spring-boot/docs/2.3.2.RELEASE/reference/htmlsingle/#using-boot-devtools)
* [Spring Data Redis (Access+Driver)](https://docs.spring.io/spring-boot/docs/2.3.2.RELEASE/reference/htmlsingle/#boot-features-redis)

## Spotless 代码格式化

### 已添加的配置

| 文件 | 变更 |
|---|---|
| `infinite-dependencies/pom.xml` | 添加 `spotless.version` 和 `google-java-format.version` 属性 |
| `pom.xml`（根） | 添加版本属性 + `pluginManagement` 声明 + `plugins` 激活 |
| `infinite-sentinel/pom.xml` | `<skip>true</skip>` 排除 fork 的阿里代码 |

### 插件配置说明

- **格式规范**：Google Java Format（AOSP 风格，4 空格缩进）
- **自动处理**：移除未使用 import、删除行尾空白、文件末尾换行
- **构建集成**：`validate` 阶段自动执行 `spotless:check`，格式不符则构建失败

### 常用命令

| 命令 | 用途 |
|---|---|
| `mvn spotless:apply` | 自动格式化所有代码 |
| `mvn spotless:check` | 仅检查格式（CI 用） |
| `mvn spotless:apply -pl <module>` | 只格式化指定模块 |

JDK 配置步骤
在 JDK 安装目录的 conf/security/java.security 文件末尾追加：
```text
infinite.encrypt.password=your-secret-key

```
```text
# Linux
vim $JAVA_HOME/conf/security/java.security
chmod 600 $JAVA_HOME/conf/security/java.security

# Windows
notepad %JAVA_HOME%\conf\security\java.security

```
配置后，所有使用该 JDK 的应用启动时自动读取密钥，无需传入任何参数：
```shell
java -jar app.jar  # 不需要 -D 参数，不需要环境变量

```
## Guides
The following guides illustrate how to use some features concretely:

### 特点
* 以nacos作为服务注册中心，dubbo提供服务调用，实现服务可视化

### 工具API
* io.adana.infinite.common.web.exception.Asserts
  Asserts.isTrue(boolean expression).throwException(CommonBzException.PARAMS_NOT_NULL);
  Asserts.isFalse(boolean expression).throwException(CommonBzException.PARAMS_NOT_NULL);
    
* io.adana.infinite.common.web.utils.FunctionUtils

run
~~~
UserBO user = new UserBO();
user.setId(1L);
user.setNickName("adana");
user.setGender(0);
FunctionUtils.run(user.getId() == 1).handle(() -> user.setUserNo("NO1"), () -> user.setUserNo("NO999999"));
~~~

apply
~~~
UserBO user = new UserBO();
user.setId(1L);
user.setNickName("adana");
user.setGender(0);
FunctionUtils.apply(user.getGender() == 1, "lisi").callback((p) -> {
            user.setNickName(p);
            return user;
        }, (p) -> {
            user.setUserName(p);
            return user;
        });
~~~

### 下载 && 运行

