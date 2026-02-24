package io.adana.infinite.framework.id.domain.snowflake.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author sakura
 * @date 2023-04-16
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurrentWorkerVO implements Serializable {


    private static final long serialVersionUID = -7660826108886141482L;

    /**
     * current workerId
     */
    private Integer workerId;

    /**
     * the current address of the single zookeeper machine.
     */
    private String zkNodeAddress;

    /**
     * the path is to store data in zookeeper.
     */
    private String nodePath;

    /**
     * the path is the file of storing workerId in zookeeper.
     */
    private String filePath;

    /**
     * the application's ip address.
     */
    private String ip;

    /**
     * the application's port.
     */
    private String port;

    /**
     * zookeeper
     */
    private String data;

    /**
     * the last time covert to the unit of milliseconds.
     */
    private Long lastTime;
}
