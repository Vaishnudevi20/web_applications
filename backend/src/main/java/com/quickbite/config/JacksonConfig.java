package com.quickbite.config;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.hibernate5.jakarta.Hibernate5JakartaModule;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> {
            Hibernate5JakartaModule hibernate5 = new Hibernate5JakartaModule();
            hibernate5.disable(Hibernate5JakartaModule.Feature.USE_TRANSIENT_ANNOTATION);
            // Explicitly add JavaTimeModule to ensure Instant serialization (was failing in tests)
            builder.modules(hibernate5, new JavaTimeModule());
            builder.featuresToDisable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        };
    }
}
