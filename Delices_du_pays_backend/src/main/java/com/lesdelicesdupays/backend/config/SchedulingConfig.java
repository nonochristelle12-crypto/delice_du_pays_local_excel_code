package com.lesdelicesdupays.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * Active les tâches planifiées et déclare l'ordonnanceur de l'application.
 */
@Configuration
@EnableScheduling // sans cette annotation, les méthodes @Scheduled sont ignorées
public class SchedulingConfig {

    @Bean
    public TaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(2); // 2 tâches peuvent s'exécuter en même temps
        scheduler.setThreadNamePrefix("delices-scheduler-"); // nom des threads dans les logs
        return scheduler;
    }
}