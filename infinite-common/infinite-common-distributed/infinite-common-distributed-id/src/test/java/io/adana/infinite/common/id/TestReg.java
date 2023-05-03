package io.adana.infinite.common.id;

/**
 * @author ywb
 * @description: regrex
 * @datetime 2023-01-09 14:14
 * @version: 1.0
 */

public class TestReg {

    public static void main(String[] args) {
        String idStr = "bac123131321abc";
        String str = idStr.replaceAll("[^0-9]", "");
        System.out.println(str);
    }
}
