package com.quickbite.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.security.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RateLimitingIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void loginRateLimit() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest("admin@quickbite.local", "Admin@123"));
        // exceed 5 attempts quickly
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void productsListingRateLimit() throws Exception {
        for (int i = 0; i < 60; i++) {
            mockMvc.perform(get("/products"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/products"))
                .andExpect(status().isTooManyRequests());
    }
}
