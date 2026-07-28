package io.adana.infinite.framework.rpc.banner;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ywb
 * @description:
 * @date 2025-02-27 11:23
 * @version 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Description {
    private String name;
    private String description;
    private int leftCellPadding = 0;
    private int rightCellPadding = 1;
}
