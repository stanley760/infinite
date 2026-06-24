package io.adana.infinite.framework.rpc.banner;

import io.adana.infinite.framework.rpc.domain.DubboConstant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @description: dubbo banner
 * @author: sakura
 * @date: 2023/10/16 16:50:26
 * @version v1.0
 */
public class DubboBanner {

    public static void show(LogoBanner logoBanner, Description... descriptionList) {
        String bannerShown = System.getProperty(DubboConstant.BANNER_SHOWN, "true");
        if (!Boolean.parseBoolean(bannerShown)) {
            return;
        }

        String bannerShownAnsiMode =
                System.getProperty(DubboConstant.BANNER_SHOWN_ANSI_MODE, "false");
        if (Boolean.parseBoolean(bannerShownAnsiMode)) {
            System.out.println(logoBanner.getBanner());
        } else {
            System.out.println(logoBanner.getPlainBanner());
        }

        List<Description> descriptions = new ArrayList<>(Arrays.asList(descriptionList));
        descriptions.add(new Description(DubboConstant.SITE + ":", DubboConstant.WEB_SITE, 0, 1));

        DescriptionBanner descriptionBanner = new DescriptionBanner();
        System.out.println(descriptionBanner.getBanner(descriptions));
    }
}
