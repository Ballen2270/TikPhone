package com.tikphone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * TikPhone Application Entry Point
 */
@SpringBootApplication
@EnableScheduling
public class TikPhoneApplication {

    public static void main(String[] args) {
        SpringApplication.run(TikPhoneApplication.class, args);
    }
}
