package com.example.campuscarpool;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class CampusCarpoolApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusCarpoolApplication.class, args);
    }

}


