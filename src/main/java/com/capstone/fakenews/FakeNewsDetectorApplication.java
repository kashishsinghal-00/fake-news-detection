package com.capstone.fakenews;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class FakeNewsDetectorApplication {
    public static void main(String[] args) {
        SpringApplication.run(FakeNewsDetectorApplication.class, args);
    }
}
