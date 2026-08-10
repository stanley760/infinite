package io.adana.infinite.framework.common.utils.json;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.adana.infinite.framework.common.exception.ServerException;
import io.vavr.control.Try;
import java.time.LocalDateTime;
import java.util.*;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/**
 * java与json之间的转换工具类
 *
 * @author sakura
 * @date 2020-12-07 19:00
 */
public class JacksonUtil {
    private static final Logger logger = LoggerFactory.getLogger(JacksonUtil.class);

    @Getter
    public static JsonMapper OBJECT_MAPPER =
            JsonMapper.builder()
                    .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                    .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .changeDefaultPropertyInclusion(
                            v -> v.withValueInclusion(JsonInclude.Include.NON_NULL))
                    .addModule(
                            new SimpleModule()
                                    .addSerializer(
                                            LocalDateTime.class,
                                            TimestampLocalDateTimeSerializer.INSTANCE)
                                    .addDeserializer(
                                            LocalDateTime.class,
                                            TimestampLocalDateTimeDeserializer.INSTANCE))
                    .build();

    public JacksonUtil() {}

    /**
     * 初始化 objectMapper 属性
     *
     * <p>通过这样的方式，使用 Spring 创建的 JsonMapper Bean
     *
     * @param jsonMapper JsonMapper 对象
     */
    public static void init(JsonMapper jsonMapper) {
        JacksonUtil.OBJECT_MAPPER = jsonMapper;
    }

    /**
     * java 对象转化为json字符串
     *
     * @param object java 对象
     * @return json 字符串
     */
    public static String toJsonString(Object object) {
        return Try.of(() -> OBJECT_MAPPER.writeValueAsString(object))
                .onFailure(
                        throwable ->
                                logger.error("Failed to convert object to JSON string", throwable))
                .getOrElseThrow(
                        throwable ->
                                new ServerException(
                                        "Failed to convert object to JSON string: "
                                                + throwable.getMessage(),
                                        throwable));
    }

    /**
     * java 对象转化为json字符串美化输出
     *
     * @param obj java 对象
     * @return json 字符串
     */
    public static String toPrettyJsonString(Object obj) {
        return Try.of(() -> OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(obj))
                .onFailure(
                        throwable ->
                                logger.error(
                                        "Failed to convert object to JSON string with PrettyPrinter",
                                        throwable))
                .getOrElseThrow(
                        throwable ->
                                new ServerException(
                                        "Failed to convert object to JSON string with PrettyPrinter: "
                                                + throwable.getMessage(),
                                        throwable));
    }

    /**
     * java 对象转化为byte数组
     *
     * @param object java 对象
     * @return byte数组
     */
    public static byte[] toJsonByteArray(Object object) {
        return Try.of(() -> OBJECT_MAPPER.writeValueAsBytes(object))
                .onFailure(
                        throwable ->
                                logger.error(
                                        "Failed to convert object to JSON byte array", throwable))
                .getOrElseThrow(
                        throwable ->
                                new ServerException(
                                        "Failed to convert object to JSON byte array: "
                                                + throwable.getMessage(),
                                        throwable));
    }

    /**
     * Json 转化为 Java 对象
     *
     * @param json Json
     * @param clazz Java 对象
     * @param <T> 类型
     * @return 该对象的类型
     */
    public static <T> T parseToObject(String json, Class<T> clazz) {
        return Try.of(() -> OBJECT_MAPPER.readValue(json, clazz))
                .onFailure(throwable -> logger.error("Failed to parse JSON to object", throwable))
                .getOrElseThrow(
                        throwable ->
                                new ServerException(
                                        "Failed to parse JSON to object: " + throwable.getMessage(),
                                        throwable));
    }

    public static <T> T parseToObject(String json, TypeReference<T> typeReference) {
        return Try.of(() -> OBJECT_MAPPER.readValue(json, typeReference))
                .onFailure(
                        throwable ->
                                logger.error(
                                        "Failed to parse JSON to object With typeReference:{}",
                                        typeReference.getType(),
                                        throwable))
                .getOrElseThrow(
                        throwable ->
                                new ServerException(
                                        "Failed to parse JSON to object: " + throwable.getMessage(),
                                        throwable));
    }

    /**
     * Json 转化为 List 集合
     *
     * @param json json字符串
     * @param clazz List集合数组
     * @param <T> List内所在的类型
     * @return List集合
     */
    public static <T> List<T> parseToList(String json, Class<T>[] clazz) {
        try {
            return OBJECT_MAPPER.readValue(
                    json, getCollectionType(OBJECT_MAPPER, List.class, clazz));
        } catch (DatabindException e) {
            logger.error("the exception happened in parseToList is:", e.getCause());
            return new ArrayList<>();
        }
    }

    public static <T> List<T> parseToList(String json, Class<T> elementClass) {
        try {
            JavaType type =
                    OBJECT_MAPPER
                            .getTypeFactory()
                            .constructCollectionType(List.class, elementClass);
            return OBJECT_MAPPER.readValue(json, type);
        } catch (DatabindException e) {
            logger.error("the exception happened in parseToList is:", e.getCause());
            return new ArrayList<>();
        }
    }

    /**
     * Json 转化为 Set 集合
     *
     * @param json Json字符串
     * @param classes Set 集合
     * @param <T> 引用类型
     * @return Set 集合
     */
    public static <T> Set<T> parseToSet(String json, Class<T>[] classes) {
        try {
            return OBJECT_MAPPER.readValue(
                    json, getCollectionType(OBJECT_MAPPER, Set.class, classes));
        } catch (DatabindException e) {
            logger.error(" the exception happened in parseToSet is:", e.getCause());
            return new HashSet<>();
        }
    }

    /**
     * JSON字符串转Collection集合
     *
     * @param json Json字符串
     * @param classes Collection数组
     * @param <T> 引用类型
     * @return Collection集合
     */
    public static <T> Collection<T> parseToCollection(String json, Class<T>[] classes) {
        try {
            return OBJECT_MAPPER.readValue(
                    json, getCollectionType(OBJECT_MAPPER, Collection.class, classes));
        } catch (DatabindException e) {
            logger.error(" the exception happened in parseToCollection is:", e.getCause());
            return null;
        }
    }

    /**
     * 获取泛型的Collection类型
     *
     * @param mapper JsonMapper对象
     * @param collectionClass 集合类型
     * @param elementClasses 元素类型数组
     * @return JavaType
     */
    public static JavaType getCollectionType(
            JsonMapper mapper, Class<?> collectionClass, Class<?>... elementClasses) {
        return mapper.getTypeFactory().constructParametricType(collectionClass, elementClasses);
    }

    public static JsonNode parseTree(String text) {
        try {
            return OBJECT_MAPPER.readTree(text);
        } catch (JacksonException e) {
            logger.error("json parse err,json:{}", text, e);
            throw new RuntimeException(e);
        }
    }

    public static JsonNode parseTree(byte[] text) {
        try {
            return OBJECT_MAPPER.readTree(text);
        } catch (JacksonException e) {
            logger.error("json parse err,json:{}", text, e);
            return null;
        }
    }

    public static boolean isTypeJSONObject(String str) {
        return !StringUtils.isBlank(str)
                && Strings.CI.startsWith(StringUtils.trim(str), "{")
                && Strings.CI.endsWith(StringUtils.trim(str), "}");
    }

    public static boolean isTypeJSONArray(String str) {
        return !StringUtils.isBlank(str)
                && Strings.CI.startsWith(StringUtils.trim(str), "[")
                && Strings.CI.endsWith(StringUtils.trim(str), "]");
    }

    public static boolean isJson(String str) {
        return isTypeJSONObject(str) || isTypeJSONArray(str);
    }
}
