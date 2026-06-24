package io.adana.infinite;

import com.taobao.text.Color;
import io.adana.infinite.framework.rpc.banner.Description;
import io.adana.infinite.framework.rpc.banner.DubboBanner;
import io.adana.infinite.framework.rpc.banner.LogoBanner;
import io.adana.infinite.framework.rpc.domain.DubboConstant;
import java.io.IOException;

/**
 * @author ywb
 * @description:
 * @date 2025-02-27 11:30
 * @version 1.0
 */
public class DubboBannerTest {

    public static void main(String[] args) {
        System.setProperty(DubboConstant.BANNER_SHOWN, "true");
        System.setProperty(DubboConstant.BANNER_SHOWN_ANSI_MODE, "true");

        LogoBanner logoBanner =
                new LogoBanner(
                        DubboBannerTest.class,
                        "/banner.txt",
                        "Welcome to system",
                        10,
                        9,
                        new Color[] {
                            Color.red,
                            Color.yellow,
                            Color.cyan,
                            Color.magenta,
                            Color.green,
                            Color.blue,
                            Color.red,
                            Color.yellow,
                            Color.cyan,
                            Color.magenta
                        },
                        true);

        DubboBanner.show(
                logoBanner,
                new Description(DubboConstant.VERSION + ":", "3.2.14", 0, 1),
                new Description(DubboConstant.SITE + ":", DubboConstant.WEB_SITE, 0, 1));

        try {
            System.in.read();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
