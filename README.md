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

#mysql

## 查询sql语句的执行过程
客户端 -》 tcp -》 服务器 （解析器-》 优化器 -》 执行器 ）-》 存储引擎

## mysql 存储引擎有哪些，区别是什么
innodb ： 有事务 + 行级锁 ，支持事务提交、回滚和崩溃恢复
myIsam： 没有事务, 表级锁


## char 和varchar 区别是什么
char ： 固定长度， 不满足给定长度，以空格填充
varchar： 非固定长度， 动态填充，不会自动以空格填充数据


## mysql有那些索引类型
b+ tree 索引 适合等值查询、范围查询

hash索引：等值查询，查询主键记录

full-text索引 ： 查询关键字等模糊like语句
  
## innodb 引擎的索引数据结构是什么？
1. b+ tree,在叶子节点存储索引 + 数据，非叶子节点存储索引键值和指向子节点的指针
2. 所有叶子节点通过指针，指向下一个节点，形成一个双向链表，可以支持快速的顺序和范围查询
3. 所有叶子节点在同一层，实现树的高度平衡，保证任何数据的增删改查路径一样


## 为什么索引用B+树，而不用红黑树
红黑树，本质是二叉树，父节点允许的最多子节点只有两个，当需要存储大量数据时，
需要增加树的高度，在查询数据时，需要经历的磁盘io次数远高于B+ 树

## 为什么索引用B+树，而不用B树
B+ 非叶子节点只存储索引，叶子节点才存储索引+ 数据； B树所有节点都是存储索引+ 数据，存储相同
B+ 叶子节点之间是一个双向链表，范围查询效率很高
