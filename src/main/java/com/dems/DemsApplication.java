package com.dems;

import com.dems.config.StorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(StorageProperties.class)
public class DemsApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemsApplication.class, args);
    }
}
