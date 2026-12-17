package com.hbcit.smartag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartAgApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartAgApplication.class, args);
    }

}
