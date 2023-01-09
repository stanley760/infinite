package io.adana.infinite.common.id.segment;

import io.adana.infinite.common.id.IdGenerator;
import io.adana.infinite.common.id.dao.IdAllocDao;
import io.adana.infinite.common.id.domain.segment.LeafAlloc;
import io.adana.infinite.common.id.domain.segment.Segment;
import io.adana.infinite.common.id.domain.segment.SegmentBuffer;
import io.adana.infinite.common.id.exception.IdGenerationException;
import io.adana.infinite.common.web.exception.Asserts;
import io.adana.infinite.common.web.exception.BaseResponse;
import io.adana.infinite.common.web.utils.CommonUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.util.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StopWatch;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * @author sakura
 * @description: segment相关业务生成id逻辑
 * @date 2023-01-03 14:24
 * @version: 1.0
 */
public class SegmentIdGenImpl implements IdGenerator {

    private static final Logger logger = LoggerFactory.getLogger(SegmentIdGenImpl.class);

    /**
     * 最大步长不超过100,0000
     */
    private static final int MAX_STEP = 1000000;
    /**
     * 一个Segment维持时间为15分钟
     */
    private static final long SEGMENT_DURATION = 15 * 60 * 1000L;

    private final ExecutorService service = new ThreadPoolExecutor(5, Integer.MAX_VALUE, 60L, TimeUnit.SECONDS, new SynchronousQueue<>(), new UpdateThreadFactory());

    private final Map<String, SegmentBuffer> cache = new ConcurrentHashMap<>();
    private IdAllocDao dao;

    public static class UpdateThreadFactory implements ThreadFactory {

        private static int threadInitNumber = 0;

        private static synchronized int nextThreadNum() {
            return threadInitNumber++;
        }

        @Override
        public Thread newThread(Runnable r) {
            return new Thread(r, "Thread-Segment-Update-" + nextThreadNum());
        }
    }

    /**
     * 定时更新数据
     */
    private void updateCacheFromDbAtEveryMinute() {
        ScheduledExecutorService scheduledService = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r);
            t.setName("check-idCache-thread");
            t.setDaemon(true);
            return t;
        });
        scheduledService.scheduleWithFixedDelay(this::updateCacheFromDb, 60, 60, TimeUnit.SECONDS);
    }

    /**
     * 从数据库中更新缓存
     */
    private void updateCacheFromDb() {
        logger.info("update cache from db");
        StopWatch sw = new StopWatch();
        sw.start("updateCacheFromDb");
        try {
            List<String> dbTags = dao.getAllTags();
            if (dbTags == null || dbTags.isEmpty()) {
                return;
            }
            List<String> cacheTags = new ArrayList<>(cache.keySet());
            Set<String> insertTagsSet = new HashSet<>(dbTags);
            Set<String> removeTagsSet = new HashSet<>(cacheTags);
            //db中新加的tags灌进cache
            for (String tmp : cacheTags) {
                if (insertTagsSet.contains(tmp)) {
                    insertTagsSet.remove(tmp);
                }
            }
            for (String tag : insertTagsSet) {
                SegmentBuffer buffer = new SegmentBuffer();
                buffer.setKey(tag);
                Segment segment = buffer.getCurrent();
                segment.setValue(new AtomicLong(0));
                segment.setMax(0);
                segment.setStep(0);
                cache.put(tag, buffer);
                logger.info("Add tag {} from db to IdCache, SegmentBuffer {}", tag, buffer);
            }
            //cache中已失效的tags从cache删除
            for (String tmp : dbTags) {
                if (removeTagsSet.contains(tmp)) {
                    removeTagsSet.remove(tmp);
                }
            }
            for (String tag : removeTagsSet) {
                cache.remove(tag);
                logger.info("Remove tag {} from IdCache", tag);
            }
        } catch (Exception e) {
            logger.warn("update cache from db exception", e);
        } finally {
            sw.stop();
        }
    }

    public void updateSegmentFromDb(String key, Segment segment) {
        StopWatch sw = new StopWatch();
        sw.start("updateSegmentFromDb");
        SegmentBuffer buffer = segment.getBuffer();
        LeafAlloc leafAlloc;
        if (!buffer.isInitOk()) {
            leafAlloc = dao.updateMaxIdAndGetLeafAlloc(key);
            buffer.setStep(leafAlloc.getStep());
            //leafAlloc中的step为DB中的step
            buffer.setMinStep(leafAlloc.getStep());
        } else if (buffer.getUpdateTimestamp() == 0) {
            leafAlloc = dao.updateMaxIdAndGetLeafAlloc(key);
            buffer.setUpdateTimestamp(System.currentTimeMillis());
            buffer.setStep(leafAlloc.getStep());
            //leafAlloc中的step为DB中的step
            buffer.setMinStep(leafAlloc.getStep());
        } else {
            long duration = System.currentTimeMillis() - buffer.getUpdateTimestamp();
            int nextStep = buffer.getStep();
            int count = 2;
            if (duration < SEGMENT_DURATION) {
                if (nextStep * count <= MAX_STEP) {
                    nextStep = nextStep * count;
                }
            } else if (duration < SEGMENT_DURATION * count) {
                //do nothing with nextStep
            } else {
                nextStep = nextStep / count >= buffer.getMinStep() ? nextStep / count : nextStep;
            }
            logger.info("leafKey[{}], step[{}], duration[{}mins], nextStep[{}]", key, buffer.getStep(), String.format("%.2f", ((double) duration / (1000 * 60))), nextStep);
            LeafAlloc temp = new LeafAlloc();
            temp.setKey(key);
            temp.setStep(nextStep);
            leafAlloc = dao.updateMaxIdByCustomStepAndGetLeafAlloc(temp);
            buffer.setUpdateTimestamp(System.currentTimeMillis());
            buffer.setStep(nextStep);
            //leafAlloc的step为DB中的step
            buffer.setMinStep(leafAlloc.getStep());
        }
        // must set value before set max
        long value = leafAlloc.getMaxId() - buffer.getStep();
        segment.getValue().set(value);
        segment.setMax(leafAlloc.getMaxId());
        segment.setStep(buffer.getStep());
        sw.stop();
    }

    /**
     * 从segment buffer中获取id
     *
     * @param buffer 双buffer
     * @return {@link BaseResponse}
     */
    public BaseResponse<String> getIdBySegmentBuffer(String prefix, final SegmentBuffer buffer) {
        readLock(prefix, buffer);
        waitAndSleep(buffer);
        writeLock(prefix, buffer);
        return BaseResponse.error(IdGenerationException.GENERATE_ID_ERROR_FROM_SEGEMENT.getMsg());
    }

    /**
     * 向双buffer读取过程
     *
     * @param buffer 双buffer
     * @return {@link BaseResponse}
     */
    private BaseResponse<String> readLock(String prefix, SegmentBuffer buffer) {
        buffer.rLock().lock();
        try {
            final Segment segment = buffer.getCurrent();
            boolean expression1 = !buffer.isNextReady();
            boolean expression2 = segment.getIdle() < 0.9 * segment.getStep();
            boolean expression3 = buffer.getThreadRunning().compareAndSet(false, true);
            if (expression1 && expression2 && expression3) {
                service.execute(() -> {
                    Segment next = buffer.getSegments()[buffer.nextPos()];
                    boolean updateOk = false;
                    try {
                        updateSegmentFromDb(buffer.getKey(), next);
                        updateOk = true;
                        logger.info("update segment {} from db {}", buffer.getKey(), next);
                    } catch (Exception e) {
                        logger.warn(buffer.getKey() + " updateSegmentFromDb exception", e);
                    } finally {
                        if (updateOk) {
                            buffer.wLock().lock();
                            buffer.setNextReady(true);
                            buffer.getThreadRunning().set(false);
                            buffer.wLock().unlock();
                        } else {
                            buffer.getThreadRunning().set(false);
                        }
                    }
                });
            }
            long value = segment.getValue().getAndIncrement();
            if (value < segment.getMax()) {
                return BaseResponse.success(StringUtils.defaultIfBlank(prefix, Strings.EMPTY) + value);
            }
        } finally {
            buffer.rLock().unlock();
        }
        return BaseResponse.error(IdGenerationException.GENERATE_ID_ERROR_FROM_SEGEMENT.getMsg());
    }

    /**
     * 向双buffer写入过程
     *
     * @param buffer 双buffer
     * @return {@link BaseResponse}
     */
    private static BaseResponse<String> writeLock(String prefix, SegmentBuffer buffer) {
        buffer.wLock().lock();
        try {
            final Segment segment = buffer.getCurrent();
            long value = segment.getValue().getAndIncrement();
            if (value < segment.getMax()) {
                return BaseResponse.success(StringUtils.defaultIfBlank(prefix, Strings.EMPTY) + value);
            }
            if (buffer.isNextReady()) {
                buffer.switchPos();
                buffer.setNextReady(false);
            } else {
                logger.error("Both two segments in {} are not ready!", buffer);
                return BaseResponse.error("Two segments are null which generating id");
            }
        } finally {
            buffer.wLock().unlock();
        }
        return BaseResponse.error(IdGenerationException.GENERATE_ID_ERROR_FROM_SEGEMENT.getMsg());
    }

    /**
     * 当前线程等待
     *
     * @param buffer 双buffer
     */
    private void waitAndSleep(SegmentBuffer buffer) {
        int roll = 0;
        try {
            while (buffer.getThreadRunning().get()) {
                roll += 1;
                if (roll > 10000) {
                    TimeUnit.MILLISECONDS.sleep(10);
                    break;
                }
            }
        } catch (InterruptedException e) {
            logger.warn("Thread {} Interrupted", Thread.currentThread().getName());
            Thread.currentThread().interrupt();
        }
    }

    public List<LeafAlloc> getAllLeafAllocs() {
        return dao.getAllLeafAllocs();
    }

    public Map<String, SegmentBuffer> getCache() {
        return cache;
    }

    public IdAllocDao getDao() {
        return dao;
    }

    public void setDao(IdAllocDao dao) {
        this.dao = dao;
    }

    @Override
    public BaseResponse<String> getNextId(String prefix, String key) {
        initKey();
        Asserts.isTrue(cache.containsKey(key)).throwException(IdGenerationException.KEY_NOT_BE_EMPTY);

        SegmentBuffer buffer = cache.get(key);
        if (!buffer.isInitOk()) {
            synchronized (buffer) {
                if (!buffer.isInitOk()) {
                    try {
                        updateSegmentFromDb(key, buffer.getCurrent());
                        logger.info("Init buffer. Update leafkey {} {} from db", key, buffer.getCurrent());
                        buffer.setInitOk(true);
                    } catch (Exception e) {
                        logger.warn("Init buffer {} exception", buffer.getCurrent(), e);
                    }
                }
            }
        }
        return getIdBySegmentBuffer(prefix, cache.get(key));

    }

    private void initKey() {
        logger.info("Init ...");
        // 确保加载到kv后才初始化成功
        updateCacheFromDb();
        updateCacheFromDbAtEveryMinute();
    }

    @Override
    public BaseResponse<List<String>> getNextId(String prefix, String key, Long count) {
        BaseResponse<String> nextId = getNextId(prefix,key);
        String idStr = CommonUtil.covert2Object(nextId, String.class);
        long firstId = Long.parseLong(idStr.replaceAll("[^0-9]", ""));
        List<String> list = new CopyOnWriteArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(prefix + (firstId + i));
        }
        Asserts.isFalse(CollectionUtils.isEmpty(list)).throwException(IdGenerationException.ID_GENERATION_ERROR);
        return BaseResponse.success(list);
    }
}
