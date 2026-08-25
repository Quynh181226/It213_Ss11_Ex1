package com.example.ex1.config;

import com.langfuse.client.LangfuseClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@ConditionalOnClass(LangfuseClient.class)
public class LangfuseConfig {

    @Value("${langfuse.public-key:pk-lf-local}")
    private String publicKey;

    @Value("${langfuse.secret-key:sk-lf-local-secret}")
    private String secretKey;

    @Value("${langfuse.host:http://localhost:3000}")
    private String host;

    @Bean
    public LangfuseClient langfuseClient() {
        log.info("Initializing Langfuse Java Client connected to host: {}", host);
        return LangfuseClient.builder()
                .url(host)
                .credentials(publicKey, secretKey)
                .build();
    }
}
