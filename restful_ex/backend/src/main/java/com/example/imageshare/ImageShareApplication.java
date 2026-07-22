package com.example.imageshare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class ImageShareApplication {

    public static void main(String[] args) {
        SpringApplication.run(ImageShareApplication.class, args);
    }
}
