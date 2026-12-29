package com.propertyrenewal.manager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class KararDeskApplication {

    public static void main(String[] args) {
        SpringApplication.run(KararDeskApplication.class, args);
    }
}
