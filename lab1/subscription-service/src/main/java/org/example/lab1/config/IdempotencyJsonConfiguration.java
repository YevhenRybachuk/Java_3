package org.example.lab1.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Надає JSON-мапер для збереження та повторного повернення відповідей POST-запитів. */
@Configuration
public class IdempotencyJsonConfiguration {
    @Bean
    @ConditionalOnMissingBean(ObjectMapper.class)
    ObjectMapper idempotencyObjectMapper() {
        return new ObjectMapper().registerModule(new JavaTimeModule());
    }
}
