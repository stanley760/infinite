package io.adana.infinite.infrabase.biz.domain.repository;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsLog;

/**
 * 短信发送日志仓储
 *
 * @author stanley
 */
public interface SmsLogRepository {

    boolean save(SmsLog log);

    Page<SmsLog> page(QueryWrapper queryWrapper, int pageNumber, int pageSize);
}
