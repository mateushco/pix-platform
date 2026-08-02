package com.pixplatform.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.pixplatform")
@EntityScan(basePackages = "com.pixplatform.domain.model")
@EnableJpaRepositories(basePackages = "com.pixplatform.domain.repository")
public class PixWorkerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PixWorkerApplication.class, args);
    }
}
