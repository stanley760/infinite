package io.adana.infinite.infrabase.biz.application.command.sms;

import io.adana.infinite.infrabase.api.domain.dto.SmsChannelResponse;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SmsChannel;
import io.adana.infinite.infrabase.biz.domain.repository.SmsChannelRepository;
import io.adana.infinite.infrabase.biz.domain.service.sms.SmsConfigCache;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 短信渠道命令处理器
 *
 * <p>凭据写入：明文传入 → Jasypt 加密存储（未配置 encryptor 时明文直通并告警，便于开发）； 读取永不回显。 写操作后广播缓存失效（多节点热生效）。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SmsChannelCommandHandler {

    private final SmsChannelRepository smsChannelRepository;
    private final SmsConfigCache smsConfigCache;
    private final ObjectProvider<StringEncryptor> encryptorProvider;

    public Long handleSave(SmsChannelSaveCommand cmd) {
        SmsChannel channel =
                cmd.getId() != null
                        ? smsChannelRepository
                                .findById(cmd.getId())
                                .orElseThrow(
                                        () -> new IllegalStateException("短信渠道不存在: " + cmd.getId()))
                        : SmsChannel.create(
                                cmd.getName(),
                                cmd.getProvider(),
                                encrypt(cmd.getApiKey()),
                                encrypt(cmd.getApiSecret()),
                                cmd.getSdkAppId(),
                                cmd.getSignName(),
                                cmd.getStatus() == null ? 1 : cmd.getStatus(),
                                cmd.getRemark());
        if (cmd.getId() != null) {
            // 更新：凭据留空 = 不变更
            channel.setName(cmd.getName());
            channel.setProvider(cmd.getProvider());
            if (cmd.getApiKey() != null && !cmd.getApiKey().isBlank()) {
                channel.setApiKey(encrypt(cmd.getApiKey()));
            }
            if (cmd.getApiSecret() != null && !cmd.getApiSecret().isBlank()) {
                channel.setApiSecret(encrypt(cmd.getApiSecret()));
            }
            channel.setSdkAppId(cmd.getSdkAppId());
            channel.setSignName(cmd.getSignName());
            channel.setStatus(cmd.getStatus() == null ? 1 : cmd.getStatus());
            channel.setRemark(cmd.getRemark());
        }
        smsChannelRepository.save(channel);
        smsConfigCache.invalidateAndBroadcast();
        return channel.getId();
    }

    public Boolean handleDelete(Long id) {
        boolean deleted = smsChannelRepository.deleteById(id);
        smsConfigCache.invalidateAndBroadcast();
        return deleted;
    }

    public List<SmsChannelResponse> handleList() {
        return smsChannelRepository.findAll().stream().map(this::toResponse).toList();
    }

    /** 明文 → ENC() 密文（已是密文原样保留；无 encryptor 时明文直通并告警） */
    private String encrypt(String plain) {
        if (plain == null || plain.isBlank() || plain.startsWith("ENC(")) {
            return plain;
        }
        StringEncryptor encryptor = encryptorProvider.getIfAvailable();
        if (encryptor == null) {
            log.warn("[SmsChannelCommandHandler] 未配置 jasypt.encryptor.password，凭据将明文存储（仅限开发环境）");
            return plain;
        }
        return "ENC(" + encryptor.encrypt(plain) + ")";
    }

    private SmsChannelResponse toResponse(SmsChannel channel) {
        SmsChannelResponse resp = new SmsChannelResponse();
        resp.setId(channel.getId());
        resp.setName(channel.getName());
        resp.setProvider(channel.getProvider());
        // 脱敏：前4位 + ***
        String apiKey = channel.getApiKey();
        resp.setApiKey(
                apiKey == null
                        ? null
                        : apiKey.length() <= 4 ? "***" : apiKey.substring(0, 4) + "***");
        resp.setSdkAppId(channel.getSdkAppId());
        resp.setSignName(channel.getSignName());
        resp.setStatus(channel.getStatus());
        resp.setRemark(channel.getRemark());
        return resp;
    }
}
