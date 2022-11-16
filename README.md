# Getting Started
### TODO
*[ ] 1.service's name which about sys-user that is developed firstly
    -- token,findUserInfo,etc
*[ ] 2.gateway interface

*[ ] 3.security framework 

*[ ] 4.dubbo-cloud framework and call some service methods
*[ ] 5. configure the centra of configuration and service which in nacos.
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


