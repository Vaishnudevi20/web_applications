package com.quickbite.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfig {

    @Bean
    public Timer productListTimer(MeterRegistry registry) {
        return Timer.builder("products.list.timer")
            .description("Time spent serving product list endpoint (including cache)")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);
    }

}