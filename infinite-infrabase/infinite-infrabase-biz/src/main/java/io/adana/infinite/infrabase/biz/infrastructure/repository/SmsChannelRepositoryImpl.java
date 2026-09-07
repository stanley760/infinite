package io.adana.infinite.infrabase.biz.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import io.adana.infinite.infrabase.biz.domain.repository.SmsChannelRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.SmsChannelConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.SmsChannelMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SmsChannelEntity;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 短信渠道仓储实现
 *
 * @author stanley
 */
@Repository
@RequiredArgsConstructor
public class SmsChannelRepositoryImpl implements SmsChannelRepository {

    private final SmsChannelMapper smsChannelMapper;
    private final SmsChannelConverter smsChannelConverter;

    @Override
    public boolean save(SmsChannel channel) {
        SmsChannelEntity entity = smsChannelConverter.toEntity(channel);
        boolean result;
        if (entity.getId() == null) {
            result = smsChannelMapper.insert(entity) > 0;
            channel.assignId(entity.getId());
        } else {
            result = smsChannelMapper.update(entity) > 0;
        }
        return result;
    }

    @Override
    public Optional<SmsChannel> findById(Long id) {
        QueryWrapper qw = QueryWrapper.create().where("id = ?", id);
        return Optional.ofNullable(smsChannelMapper.selectOneByQuery(qw))
                .map(smsChannelConverter::toDomain);
    }

    @Override
    public List<SmsChannel> findAll() {
        return smsChannelMapper.selectListByQuery(QueryWrapper.create()).stream()
                .map(smsChannelConverter::toDomain)
                .toList();
    }

    @Override
    public boolean deleteById(Long id) {
        return smsChannelMapper.deleteById(id) > 0;
    }
}
