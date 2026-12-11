package com.sirh.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.sirh")
@EntityScan(basePackages = "com.sirh")
@EnableJpaRepositories(basePackages = "com.sirh")
@EnableScheduling
public class SirhApplication {

    public static void main(String[] args) {
        SpringApplication.run(SirhApplication.class, args);
    }
}
