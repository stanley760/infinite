package io.adana.dependencies.util;

import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * @author stanley
 * @description: the testing of bcrypt.
 * @datetime 2023-07-27 15:22
 * @version: 1.0
 */
@Slf4j
@SpringBootTest
public class BcryptTest {

    @Test
    public void test() {
        String password = "123456";
        String encrypted = BCrypt.hashpw(password, BCrypt.gensalt());
        log.info("encrypted:" + encrypted);
        boolean result = BCrypt.checkpw(password, encrypted);
        log.info("result:" + result);
        boolean checked = BCrypt.checkpw("112233", encrypted);
        log.info("checked:" + checked);
    }
}
