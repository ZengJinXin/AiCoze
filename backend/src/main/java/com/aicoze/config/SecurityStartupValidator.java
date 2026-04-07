package com.aicoze.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 开启鉴权时必须配置 api-key，避免误部署为「全开」。
 */
@Component
@ConditionalOnProperty(name = "aicoze.security.enabled", havingValue = "true")
public class SecurityStartupValidator implements ApplicationRunner {

    private final SecurityProperties securityProperties;

    public SecurityStartupValidator(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        String k = securityProperties.getApiKey();
        if (k == null || k.trim().isEmpty()) {
            throw new IllegalStateException(
                    "aicoze.security.enabled=true 时必须配置 aicoze.security.api-key（或环境变量）"
            );
        }
    }
}
