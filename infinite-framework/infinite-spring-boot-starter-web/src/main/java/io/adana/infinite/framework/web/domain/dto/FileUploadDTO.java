package io.adana.infinite.framework.web.domain.dto;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author stanley.yang
 * @description: 返回文件上传结果的DTO
 * @date 2025-02-26 11:03
 * @version 1.0
 */
@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileUploadDTO {

    private String path;

    private Integer currentTime;

    private boolean uploadComplete;

    private int code;

    private Map<Integer, String> chunkMd5Info;

    private List<Integer> missChunks;

    private long size;

    private String fileExt;

    private String fileId;
}
