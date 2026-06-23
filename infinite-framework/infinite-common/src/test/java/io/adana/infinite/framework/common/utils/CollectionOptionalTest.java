package io.adana.infinite.framework.common.utils;

import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * @author sakura
 * @description: collectionOptional unit testing which the function is similar to the class of
 *     Optional.
 * @date 2023-03-03 14:30
 * @version 1.0
 */
@Slf4j
@SpringBootTest(classes = CollectionOptionalTest.class)
class CollectionOptionalTest {

    @Test
    void testFunctional() {
        List<String> strList = null;

        CollectionOptional<String> nullList = CollectionOptional.ofNullable(strList);
        boolean flag = nullList.isPresent();
        log.info("--------------- isPresent --------------");
        log.info("isPresent:{}", flag);
        strList = new ArrayList<>();
        strList.add("aaaa");
        strList.add("Bbbb");
        strList.add("cccc");
        CollectionOptional<String> optionList = CollectionOptional.of(strList);
        log.info("------------ ifPresent --------------");
        optionList.ifPresent(ls -> ls.forEach(log::info));
        Collection<String> strings = optionList.get();
        log.info("----------------- get ---------------");
        strings.forEach(log::info);
        log.info("--------------- filter --------------");
        CollectionOptional<String> cccc = optionList.filter(ls -> ls.contains("Bbbb"));
        log.info("filter:{}", cccc.toString());
    }
}
