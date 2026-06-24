package io.adana.infinite.framework.rpc.banner;

import com.taobao.text.ui.TableElement;
import com.taobao.text.util.RenderUtil;
import java.util.List;

/**
 * @author ywb
 * @description:
 * @date 2025-02-27 11:25
 * @version 1.0
 */
public class DescriptionBanner {
    public String getBanner(List<Description> descriptions) {
        TableElement table = new TableElement();
        for (Description description : descriptions) {
            table.leftCellPadding(description.getLeftCellPadding())
                    .rightCellPadding(description.getRightCellPadding())
                    .row(description.getName(), description.getDescription());
        }

        return RenderUtil.render(table);
    }
}
