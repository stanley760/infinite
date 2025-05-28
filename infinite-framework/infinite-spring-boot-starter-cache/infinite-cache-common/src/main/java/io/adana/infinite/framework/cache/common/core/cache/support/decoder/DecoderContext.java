package io.adana.infinite.framework.cache.common.core.cache.support.decoder;

import lombok.Getter;
import lombok.Setter;

import java.nio.charset.StandardCharsets;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-28 9:14
 * @version: 1.0
 */
@Getter
public class DecoderContext {

    private final byte[] buffer;
    @Setter
    private int currentIndex;
    private final boolean useIdentityNumber;
    private final DecoderMap decoderMap;

    public DecoderContext(byte[] buffer, boolean useIdentityNumber, DecoderMap decoderMap) {
        this.buffer = buffer;
        this.useIdentityNumber = useIdentityNumber;
        this.decoderMap = decoderMap;
        this.currentIndex = useIdentityNumber ? 4 : 0;
    }

    public void moveIndex(int offset) {
        this.currentIndex += offset;
    }

    /**
     * 从缓冲区读取一个整数
     */
    public int readInt(int index) {
        int x = buffer[index] & 0xFF;
        x = (x << 8) | (buffer[index + 1] & 0xFF);
        x = (x << 8) | (buffer[index + 2] & 0xFF);
        x = (x << 8) | (buffer[index + 3] & 0xFF);
        return x;
    }

    /**
     * 从缓冲区读取一个短整数
     */
    public short readShort(int index) {
        int x = buffer[index] & 0xFF;
        x = (x << 8) | (buffer[index + 1] & 0xFF);
        return (short) x;
    }

    /**
     * 从缓冲区读取字符串
     */
    public String readString(int index, int length) {
        return new String(buffer, index, length, StandardCharsets.UTF_8);
    }

    /**
     * 解析头部信息获取身份标识
     */
    public int parseHeader() {
        int x = 0;
        x = x | (buffer[0] & 0xFF);
        x <<= 8;
        x = x | (buffer[1] & 0xFF);
        x <<= 8;
        x = x | (buffer[2] & 0xFF);
        x <<= 8;
        x = x | (buffer[3] & 0xFF);
        return x;
    }
}
