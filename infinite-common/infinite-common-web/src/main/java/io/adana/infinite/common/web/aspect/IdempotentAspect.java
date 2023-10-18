package io.adana.infinite.common.web.aspect;

import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * @author ywb
 * @description: the aspector of implementing idempotence
 * @datetime 2023-10-18 17:50
 * @version: 1.0
 */
@Aspect
@Component
public class IdempotentAspect {

    private static final Logger log = LoggerFactory.getLogger(IdempotentAspect.class);


}
