package com.example._pz12;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling           // вмикає підтримку @Scheduled (cron-джоба)
@ConfigurationPropertiesScan // автоматично знаходить всі @ConfigurationProperties класи
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

}
