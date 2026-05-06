package com.core.kenny.demo.flashsaledemo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class FlashsaledemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlashsaledemoApplication.class, args);
    }

}
