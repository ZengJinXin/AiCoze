package com.aicoze.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        /*
         * 浏览器在部分场景会对请求带上 Origin（非简单 POST 还会先发 OPTIONS 预检）。
         * 若仅放行 Vite 5173，则从 Nginx（如 :9090）打开前端时 Origin 为 http://127.0.0.1:9090，
         * Spring CORS 校验失败会返回 403。公网域名部署时请再增加对应 https://your.domain 等 pattern。
         */
        registry.addMapping("/api/**")
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false);
    }
}
