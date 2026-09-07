package io.adana.infinite.infrabase.biz.infrastructure.repository;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsTemplate;
import io.adana.infinite.infrabase.biz.domain.repository.SmsTemplateRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.SmsTemplateConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.SmsTemplateMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsTemplateEntity;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 短信模板仓储实现
 *
 * @author stanley
 */
@Repository
@RequiredArgsConstructor
public class SmsTemplateRepositoryImpl implements SmsTemplateRepository {

    private final SmsTemplateMapper smsTemplateMapper;
    private final SmsTemplateConverter smsTemplateConverter;

    @Override
    public boolean save(SmsTemplate template) {
        SmsTemplateEntity entity = smsTemplateConverter.toEntity(template);
        boolean result;
        if (entity.getId() == null) {
            result = smsTemplateMapper.insert(entity) > 0;
            template.assignId(entity.getId());
        } else {
            result = smsTemplateMapper.update(entity) > 0;
        }
        return result;
    }

    @Override
    public List<SmsTemplate> findAll() {
        return smsTemplateMapper.selectListByQuery(QueryWrapper.create()).stream()
                .map(smsTemplateConverter::toDomain)
                .toList();
    }

    @Override
    public Optional<SmsTemplate> findByCode(String code) {
        QueryWrapper qw = QueryWrapper.create().where("code = ?", code);
        return Optional.ofNullable(smsTemplateMapper.selectOneByQuery(qw))
                .map(smsTemplateConverter::toDomain);
    }

    @Override
    public Optional<SmsTemplate> findById(Long id) {
        QueryWrapper qw = QueryWrapper.create().where("id = ?", id);
        return Optional.ofNullable(smsTemplateMapper.selectOneByQuery(qw))
                .map(smsTemplateConverter::toDomain);
    }

    @Override
    public boolean existsByCodeAndIdNot(String code, Long id) {
        QueryWrapper qw = QueryWrapper.create().where("code = ?", code);
        if (id != null) {
            qw.and("id != ?", id);
        }
        return smsTemplateMapper.selectCountByQuery(qw) > 0;
    }

    @Override
    public boolean deleteById(Long id) {
        return smsTemplateMapper.deleteById(id) > 0;
    }

    @Override
    public Page<SmsTemplate> page(QueryWrapper queryWrapper, int pageNumber, int pageSize) {
        Page<SmsTemplateEntity> page =
                smsTemplateMapper.paginate(pageNumber, pageSize, queryWrapper);
        Page<SmsTemplate> result = new Page<>();
        result.setPageNumber(page.getPageNumber());
        result.setPageSize(page.getPageSize());
        result.setTotalRow(page.getTotalRow());
        result.setRecords(page.getRecords().stream().map(smsTemplateConverter::toDomain).toList());
        return result;
    }
}
