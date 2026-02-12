package com.example.domoupravitel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DomoupravitelApplication {

    public static void main(String[] args) {
        SpringApplication.run(DomoupravitelApplication.class, args);
    }

}
