package com.dss.armoury;

import com.dss.armoury.config.ArmouryProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ArmouryProperties.class)
public class ArmouryNotesApplication {
    public static void main(String[] args) {
        SpringApplication.run(ArmouryNotesApplication.class, args);
    }
}
