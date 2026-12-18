package com.blanketrun;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BlanketRunApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlanketRunApplication.class, args);
    }
}
