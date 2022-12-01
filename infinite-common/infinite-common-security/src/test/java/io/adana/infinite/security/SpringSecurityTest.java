package io.adana.infinite.security;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.junit4.SpringRunner;

/**
 * @author ywb
 * @description:
 * @datetime 2022-12-01 9:53
 * @version: 1.0
 */
@RunWith(SpringRunner.class)
@SpringBootTest
public class SpringSecurityTest {

    @Test
    public void testSecurity() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof UserDetails) {
            String username = ((UserDetails) principal).getUsername();
        } else {
            String username = principal.toString();
        }
    }
}
