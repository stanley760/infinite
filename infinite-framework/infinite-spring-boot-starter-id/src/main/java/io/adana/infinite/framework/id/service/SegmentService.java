package io.adana.infinite.framework.id.service;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.id.domain.LeafProperties;
import io.adana.infinite.framework.id.domain.constant.LeafConstant;
import io.adana.infinite.framework.id.exception.DistributedIdException;
import io.adana.infinite.framework.id.segment.SegmentIDGen;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Segment ID Service - implements IdGenerator interface
 * Follows Meituan Leaf's segment pattern
 *
 * @author stanley
 * @version v1.0
 * @description identity generator with segment.
 * @date 2025/04/18 00:18
 **/
@Slf4j
@Service("SegmentService")
@RequiredArgsConstructor
public class SegmentService implements IdGenerator {

    private final LeafProperties leafProperties;
    private final SegmentIDGen segmentIDGen;

    /**
     * Get next ID for a key with optional prefix
     *
     * @param prefix optional prefix (e.g., "ORD")
     * @param key    business key (e.g., "order")
     * @return BaseResponse with generated ID
     */
    @Override
    public BaseResponse<String> getNextId(String prefix, String key) {
        try {
            // Validate inputs
            validateInputs(prefix, key);

            // Check if segment mode is enabled
            Asserts.isTrue(leafProperties.getSegmentEnable())
                    .throwException(DistributedIdException.SEGMENT_MODE_ENABLE_ERROR);

            // Generate ID
            long id = segmentIDGen.getNextId(key);

            // Add prefix if provided
            String result = StringUtils.isNotBlank(prefix)
                    ? prefix + id
                    : String.valueOf(id);

            return BaseResponse.success(result);

        } catch (Exception e) {
            log.error("Failed to generate segment ID for key: {}", key, e);
            return BaseResponse.error(e.getMessage());
        }
    }

    /**
     * Batch get next IDs
     *
     * @param prefix optional prefix
     * @param key    business key
     * @param count  number of IDs to generate
     * @return BaseResponse with list of generated IDs
     */
    @Override
    public BaseResponse<List<String>> getNextId(String prefix, String key, int count) {
        try {
            // Validate inputs
            validateInputs(prefix, key);
            Asserts.isTrue(count > 0 && count <= LeafConstant.MAX_BATCH_SIZE)
                    .throwException(DistributedIdException.BATCH_SIZE_OUT_OF_RANGE);

            // Check if segment mode is enabled
            Asserts.isTrue(leafProperties.getSegmentEnable())
                    .throwException(DistributedIdException.SEGMENT_MODE_ENABLE_ERROR);

            // Generate IDs
            List<String> ids = new ArrayList<>(count);
            String finalPrefix = StringUtils.defaultIfBlank(prefix, "");

            for (int i = 0; i < count; i++) {
                long id = segmentIDGen.getNextId(key);
                ids.add(finalPrefix + id);
            }

            return BaseResponse.success(ids);

        } catch (Exception e) {
            log.error("Failed to generate batch segment IDs for key: {}, count: {}", key, count, e);
            return BaseResponse.error(e.getMessage());
        }
    }

    /**
     * Validate input parameters
     */
    private void validateInputs(String prefix, String key) {
        Asserts.isTrue(StringUtils.isNotBlank(key))
                .throwException(DistributedIdException.KEY_NOT_BE_EMPTY);

        // Validate prefix only contains alphanumeric characters if provided
        if (StringUtils.isNotBlank(prefix)) {
            Asserts.isTrue(prefix.matches("^[a-zA-Z0-9_-]+$"))
                    .throwException(DistributedIdException.INVALID_PREFIX);
        }
    }
}

