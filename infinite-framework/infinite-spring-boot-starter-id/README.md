# LEAF分布式id子项目代码改造

### TODO

*[x] 实现生成id自定义长度
*[ ] 实现segment功能，及自定义配置切换不同id生成算法器（后期）

# api使用手册

### 1.引入依赖包

```
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-id</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### 2. api调用方法

引入依赖

```
@Autowired
private DistributedIdApi distributedIdApi;
```

单元测试用例

```java

@Slf4j
@RunWith(SpringRunner.class)
@SpringBootApplication(scanBasePackages = "io.adana.infinite.common")
@SpringBootTest(classes = DistributedIdTestApplication.class)
public class DistributedIdTestApplication {

    @Autowired
    private DistributedIdApi distributedIdApi;

    @Test
    public void generatorId() {
        BaseResponse<String> order = distributedIdApi.getNextId("order");
        log.info(JacksonUtil.toJsonString(order));
    }
}
```

#### a.生成单个不带前缀的id

调用方法

```
String orderNo = distributedIdApi.getNextId("order");
log.info(JacksonUtil.toJsonString(order));
```

打印输出

```json
{
  "code": 0,
  "msg": "success",
  "data": "1657308532862615646"
}
```

#### b.批量生成十个不带前缀的id

调用方法

```
BaseResponse<List<String>> user = distributedIdApi.getNextId("user", 10);
log.info(JacksonUtil.toJsonString(order));
```

打印输出

```json
{
  "code": 0,
  "msg": "success",
  "data": [
    "1657304219620737071",
    "1657304219620737072",
    "1657304219620737073",
    "1657304219620737074",
    "1657304219620737075",
    "1657304219620737076",
    "1657304219620737077",
    "1657304219620737078",
    "1657304219620737079",
    "1657304219620737080"
  ]
}
```

#### c.生成带前缀的单个id

调用方法

```
BaseResponse<String> user = distributedIdApi.getNextId("U", "user");
log.info("resp: {}", JacksonUtil.toJsonString(user));
```

打印输出

```json
{
  "code": 0,
  "msg": "success",
  "data": "U1657354417101340748"
}
```

#### d.生成多个带前缀的id列表

调用方法

```
BaseResponse<List<String>> resp = distributedIdApi.getNextId("U", "user", 5);
log.info(JacksonUtil.toJsonString(resp));
```

打印输出

```json
{
  "code": 0,
  "msg": "success",
  "data": [
    "U1657361678410448947",
    "U1657361678410448948",
    "U1657361678410448949",
    "U1657361678410448950",
    "U1657361678410448951"
  ]
}
```
