package com.away.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AwayCoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(AwayCoreApplication.class, args);
    }
}
