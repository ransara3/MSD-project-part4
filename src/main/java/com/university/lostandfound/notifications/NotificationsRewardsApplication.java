package com.university.lostandfound.notifications;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class NotificationsRewardsApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotificationsRewardsApplication.class, args);
    }
}
