package io.adana.infinite.infrabase.biz.domain.repository;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import java.util.List;
import java.util.Optional;

/**
 * 短信模板仓储
 *
 * @author stanley
 */
public interface SmsTemplateRepository {

    boolean save(SmsTemplate template);

    List<SmsTemplate> findAll();

    Optional<SmsTemplate> findByCode(String code);

    Optional<SmsTemplate> findById(Long id);

    boolean existsByCodeAndIdNot(String code, Long id);

    boolean deleteById(Long id);

    Page<SmsTemplate> page(QueryWrapper queryWrapper, int pageNumber, int pageSize);
}
