package io.adana.infinite.framework.cache.jedis.executor;

import io.adana.infinite.framework.cache.jedis.cache.JedisCache;
import io.adana.infinite.framework.cache.jedis.enums.CommandType;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/09 22:48
 **/
public class JedisCommandExecutor implements JedisCacheCommand {
    
    @Override
    public Object getCommands(JedisCache<?, ?> cache, CommandType type) {
        if (type == CommandType.READ && cache.config.isReadFromSlave()) {
            int[] weights = cache.config.getSlaveReadWeights();
            WeightedRandom random = new WeightedRandom(weights);
            int index = random.nextIndex();
            if (cache.config.getSlaves() != null) {
                return cache.config.getSlaves()[index];
            } else {
                return cache.config.getJedisSlavePools()[index].getResource();
            }
        }
        return cache.config.getJedis() != null ?
                cache.config.getJedis() :
                cache.config.getJedisPool().getResource();
    }

    private static class WeightedRandom {
        private static final ThreadLocalRandom RANDOM = ThreadLocalRandom.current();
        private final int[] weights;
        private final int totalWeight;

        public WeightedRandom(int[] weights) {
            this.weights = weights;
            this.totalWeight = Arrays.stream(weights).sum();
        }

        public int nextIndex() {
            int r = RANDOM.nextInt(totalWeight);
            int sum = 0;
            for (int i = 0; i < weights.length; i++) {
                sum += weights[i];
                if (r < sum) {
                    return i;
                }
            }
            return weights.length - 1;
        }
    }
}
