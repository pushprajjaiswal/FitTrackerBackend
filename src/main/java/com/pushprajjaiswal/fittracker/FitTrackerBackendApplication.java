package com.pushprajjaiswal.fittracker;

import com.pushprajjaiswal.fittracker.security.jwt.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
public class FitTrackerBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(FitTrackerBackendApplication.class, args);
    }
}
