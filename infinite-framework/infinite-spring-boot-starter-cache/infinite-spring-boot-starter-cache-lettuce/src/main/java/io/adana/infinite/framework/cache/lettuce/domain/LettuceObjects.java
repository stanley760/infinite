package io.adana.infinite.framework.cache.lettuce.domain;

import io.lettuce.core.api.StatefulConnection;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/01/06 21:36
 **/
@Getter
@Setter
public class LettuceObjects<K, V> {
    private StatefulConnection<K, V> connection;
    private Object commands;
    private Object asyncCommands;
    private Object reactiveCommands;
}
