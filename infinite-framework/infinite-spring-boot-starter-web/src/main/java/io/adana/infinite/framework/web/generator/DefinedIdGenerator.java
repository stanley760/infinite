package io.adana.infinite.framework.web.generator;

import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.keygen.IKeyGenerator;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.utils.json.Json2ObjectUtil;
import io.adana.infinite.framework.web.domain.constant.WebConstant;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.framework.web.exception.CommonWebException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * @author sakura
 * @description: 自定义分布式 ID 生成器
 * 根据实体类的 @Table 注解中的表名动态生成 ID key
 * 如果实体类没有 @Table 注解或表名为空，则使用默认的 key
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefinedIdGenerator implements IKeyGenerator {

    private final DistributedIdApi distributedIdApi;

    /**
     * 生成分布式 ID
     * 
     * @param entity 实体对象
     * @param keyColumn 主键列名
     * @return 生成的 ID
     */
    @Override
    public Object generate(Object entity, String keyColumn) {
        // 从实体类的 @Table 注解中获取表名作为 ID key
        String idKey = extractTableName(entity);
        
        // 调用分布式 ID API 生成 ID
        BaseResponse<String> resp = distributedIdApi.getNextId(idKey);
        String data = Json2ObjectUtil.covert2Object(resp, String.class);
        
        // 验证生成的 ID 是否有效
        Asserts.isFalse(StringUtils.isBlank(data)).throwException(CommonWebException.GET_NEXT_ID_ERROR);
        
        log.debug("Generated ID for table [{}]: {}", idKey, data);
        return data;
    }

    /**
     * 从实体类的 @Table 注解中提取表名
     * 如果没有 @Table 注解或表名为空，则使用默认的 key
     * 
     * @param entity 实体对象
     * @return 表名或默认 key
     */
    private String extractTableName(Object entity) {
        if (entity == null) {
            log.warn("Entity is null, using default ID key: {}", WebConstant.ID_KEY);
            return WebConstant.ID_KEY;
        }

        Class<?> entityClass = entity.getClass();
        Table tableAnnotation = entityClass.getAnnotation(Table.class);

        if (tableAnnotation == null) {
            log.debug("Entity [{}] has no @Table annotation, using default ID key: {}", 
                    entityClass.getSimpleName(), WebConstant.ID_KEY);
            return WebConstant.ID_KEY;
        }

        String tableName = tableAnnotation.value();
        if (StringUtils.isBlank(tableName)) {
            log.debug("Entity [{}] has empty table name, using default ID key: {}", 
                    entityClass.getSimpleName(), WebConstant.ID_KEY);
            return WebConstant.ID_KEY;
        }

        // 返回表名作为 ID key
        return tableName;
    }
}
