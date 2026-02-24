package io.adana.infinite.framework.id.domain.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


/**
 * @author sakura
 * @description the struct of upload data.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EndPoint {

    private String ip;

    private String port;

    private Long currentTime;

    public EndPoint ip(String ip) {
        this.ip = ip;
        return this;
    }

    public EndPoint port(String port) {
        this.port = port;
        return this;
    }

    public EndPoint currentTime(Long currentTime) {
        this.currentTime = currentTime;
        return this;
    }
}
