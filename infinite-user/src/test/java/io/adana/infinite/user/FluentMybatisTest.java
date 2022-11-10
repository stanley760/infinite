//package io.adana.infinite.user;
//
//import cn.org.atool.generator.FileGenerator;
//import cn.org.atool.generator.annotation.Table;
//import cn.org.atool.generator.annotation.Tables;
//import org.junit.Test;
//
//
///**
// * @author ywb
// * @description: generate the class with fluent-mybatis
// * @datetime 2022-11-10 9:54
// * @version: 1.0
// */
//public class FluentMybatisTest {
//    public static final String url = "jdbc:mysql://localhost:3306/infinite?useUnicode=true&characterEncoding=utf8";
//
//
////    @Test
//    public void testGenerate() {
//        FileGenerator.build(Empty.class);
//    }
//
//    @Tables(
//            // 设置数据库连接信息
//            url = url, username = "root", password = "root",
//            // 设置entity类生成src目录, 相对于 user.dir
//            srcDir = "src/main/java",
//            // 设置entity类的package值
//            basePack = "io.adana.infinite.user.domain.po",
//            // 设置dao接口和实现的src目录, 相对于 user.dir
//            daoDir = "src/main/java",
//            // 设置哪些表要生成Entity文件
//            tables = {@Table(value = {"t_user"}, tablePrefix = "t_")}
//    )
//    static class Empty {
//    }
//}
