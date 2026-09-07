package io.adana.infinite.infrabase.biz.domain.repository;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import java.util.List;
import java.util.Optional;

/**
 * 短信渠道仓储
 *
 * @author stanley
 */
public interface SmsChannelRepository {

    boolean save(SmsChannel channel);

    Optional<SmsChannel> findById(Long id);

    List<SmsChannel> findAll();

    boolean deleteById(Long id);
}
