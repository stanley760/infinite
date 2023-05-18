package io.adana.common.drools;

import org.kie.api.KieServices;
import org.kie.api.builder.KieFileSystem;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DroolsConfig {

    public KieFileSystem kieFileSystem() {
        KieServices services = KieServices.Factory.get();
        KieFileSystem fileSystem = services.newKieFileSystem();

        return fileSystem;
    }
}
