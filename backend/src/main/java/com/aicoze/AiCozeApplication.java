package com.aicoze;

import com.aicoze.config.DingTalkProperties;
import com.aicoze.config.LlmProperties;
import com.aicoze.config.RetryProperties;
import com.aicoze.config.SchedulerProperties;
import com.aicoze.config.SecurityProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties({
        LlmProperties.class,
        SecurityProperties.class,
        RetryProperties.class,
        SchedulerProperties.class,
        DingTalkProperties.class,
})
@EnableScheduling
public class AiCozeApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiCozeApplication.class, args);
    }
}
