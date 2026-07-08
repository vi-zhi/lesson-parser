package com.lessonparser.config;

import com.lessonparser.mock.MockAIProvider;
import com.lessonparser.provider.AIProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AIProviderConfig {

    @Bean
    public AIProvider aiProvider(MockAIProvider mockAIProvider) {
        return mockAIProvider;
    }
}
