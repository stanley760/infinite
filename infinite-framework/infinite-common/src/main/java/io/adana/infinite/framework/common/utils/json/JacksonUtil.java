package io.adana.infinite.framework.common.utils.json;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.adana.infinite.framework.common.exception.ServerException;
import io.vavr.control.Try;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * @author sakura
 * @description java与json之间的转换工具类
 * @date 2020-12-07 19:00
 */
public class JacksonUtil {
    private static final Logger logger = LoggerFactory.getLogger(JacksonUtil.class);
    @Getter
    public static ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    static {
        OBJECT_MAPPER.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        OBJECT_MAPPER.setSerializationInclusion(JsonInclude.Include.NON_NULL); // 忽略 null 值
        // 解决 LocalDateTime 的序列化
        SimpleModule simpleModule = new JavaTimeModule()
                .addSerializer(LocalDateTime.class, TimestampLocalDateTimeSerializer.INSTANCE)
                .addDeserializer(LocalDateTime.class, TimestampLocalDateTimeDeserializer.INSTANCE);
        OBJECT_MAPPER.registerModules(simpleModule);
    }

    public JacksonUtil() {

    }

    /**
     * 初始化 objectMapper 属性
     * <p>
     * 通过这样的方式，使用 Spring 创建的 ObjectMapper Bean
     *
     * @param objectMapper ObjectMapper 对象
     */
    public static void init(ObjectMapper objectMapper) {
        JacksonUtil.OBJECT_MAPPER = objectMapper;
    }

    /**
     * java 对象转化为json字符串
     *
     * @param object java 对象
     * @return json 字符串
     */
    public static String toJsonString(Object object) {
        return Try.of(() -> OBJECT_MAPPER.writeValueAsString(object))
                .onFailure(throwable -> logger.error("Failed to convert object to JSON string", throwable))
                .getOrElseThrow(throwable -> new ServerException(
                        "Failed to convert object to JSON string: " + throwable.getMessage(), throwable));
    }

    /**
     * java 对象转化为json字符串美化输出
     *
     * @param obj java 对象
     * @return json 字符串
     */
    public static String toPrettyJsonString(Object obj) {
        return Try.of(() -> OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(obj))
                .onFailure(throwable -> logger.error("Failed to convert object to JSON string with PrettyPrinter", throwable))
                .getOrElseThrow(throwable -> new ServerException(
                        "Failed to convert object to JSON string with PrettyPrinter: " + throwable.getMessage(), throwable));
    }

    /**
     * java 对象转化为byte数组
     *
     * @param object java 对象
     * @return byte数组
     */
    public static byte[] toJsonByteArray(Object object) {
        return Try.of(() -> OBJECT_MAPPER.writeValueAsBytes(object))
                .onFailure(throwable -> logger.error("Failed to convert object to JSON byte array", throwable))
                .getOrElseThrow(throwable -> new ServerException(
                        "Failed to convert object to JSON byte array: " + throwable.getMessage(), throwable));
    }

    /**
     * Json 转化为 Java 对象
     *
     * @param json  Json
     * @param clazz Java 对象
     * @param <T>   类型
     * @return 该对象的类型
     */
    public static <T> T parseToObject(String json, Class<T> clazz) {
        return Try.of(() -> OBJECT_MAPPER.readValue(json, clazz))
                .onFailure(throwable -> logger.error("Failed to parse JSON to object", throwable))
                .getOrElseThrow(throwable -> new ServerException(
                        "Failed to parse JSON to object: " + throwable.getMessage(), throwable));
    }

    /**
     * Json 转化为 List 集合
     *
     * @param json  json字符串
     * @param clazz List集合数组
     * @param <T>   List内所在的类型
     * @return List集合
     */
    public static <T> List<T> parseToList(String json, Class<T>[] clazz) {
        try {
            return OBJECT_MAPPER.readValue(json, getCollectionType(OBJECT_MAPPER, List.class, clazz));
        } catch (JsonProcessingException e) {
            logger.error("the exception happened in parseToList is:", e.getCause());
            throw new RuntimeException();
        }

    }

    /**
     * Json 转化为 Set 集合
     *
     * @param json    Json字符串
     * @param classes Set 集合
     * @param <T>     引用类型
     * @return Set 集合
     */
    public static <T> Set<T> parseToSet(String json, Class<T>[] classes) {
        try {
            return OBJECT_MAPPER.readValue(json, getCollectionType(OBJECT_MAPPER, Set.class, classes));
        } catch (JsonProcessingException e) {
            logger.error(" the exception happened in parseToSet is:", e.getCause());
            throw new RuntimeException();
        }
    }

    /**
     * JSON字符串转Collection集合
     *
     * @param json    Json字符串
     * @param classes Collection数组
     * @param <T>     引用类型
     * @return Collection集合
     */
    public static <T> Collection<T> parseToCollection(String json, Class<T>[] classes) {
        try {
            return OBJECT_MAPPER.readValue(json, getCollectionType(OBJECT_MAPPER, Collection.class, classes));
        } catch (JsonProcessingException e) {
            logger.error(" the exception happened in parseToCollection is:", e.getCause());
            throw new RuntimeException();
        }
    }

    /**
     * 获取泛型的Collection类型
     *
     * @param mapper          objectMapper对象
     * @param collectionClass 集合类型
     * @param elementClasses  元素类型数组
     * @return JavaType
     */
    public static JavaType getCollectionType(ObjectMapper mapper, Class<?> collectionClass, Class<?>... elementClasses) {
        return mapper.getTypeFactory().constructParametricType(collectionClass, elementClasses);
    }

    public static JsonNode parseTree(String text) {
        try {
            return OBJECT_MAPPER.readTree(text);
        } catch (IOException e) {
            logger.error("json parse err,json:{}", text, e);
            throw new RuntimeException(e);
        }
    }

    public static JsonNode parseTree(byte[] text) {
        try {
            return OBJECT_MAPPER.readTree(text);
        } catch (IOException e) {
            logger.error("json parse err,json:{}", text, e);
            throw new RuntimeException(e);
        }
    }
}
