package io.adana.infinite.framework.web.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * @author stanley
 */

@AllArgsConstructor
@Getter
public enum UploadMode {


    RANDOM_ACCESS("RandomFileUploadStrategy"),

    MAPPED_BYTEBUFFER("MappedByteBufferStrategy");

    private final String value;
}
