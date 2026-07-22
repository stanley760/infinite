package io.adana.infinite.system.domain.exception;

import io.adana.infinite.framework.common.exception.ResultCode;
import io.adana.infinite.framework.common.exception.ServerException;
import java.text.MessageFormat;

/**
 * 聚合根未找到异常
 *
 * <p>替代命令处理器中重复出现的 {@code findById().orElseThrow(() -> new ServerException(...))} 模式。 配合 Repository
 * 的 {@code findOrThrow()} 默认方法使用。
 *
 * @author stanley
 */
public class AggregateNotFoundException extends ServerException {

    public AggregateNotFoundException(String aggregateType, Object id) {
        super(String.format("%s not found: %s", aggregateType, id), 404);
    }

    public AggregateNotFoundException(String aggregateType, Object id, ResultCode resultCode) {
        super(MessageFormat.format(resultCode.getMsg(), id), resultCode.getCode());
    }
}
