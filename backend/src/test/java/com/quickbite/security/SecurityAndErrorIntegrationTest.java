package com.quickbite.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.category.Category;
import com.quickbite.category.CategoryRepository;
import com.quickbite.product.dto.CreateProductRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityAndErrorIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CategoryRepository categoryRepository;

    Long categoryId;
    String adminToken;
    String userToken;

    @BeforeEach
    void init() throws Exception {
        Category c = Category.builder().name("TempCat").active(true).build();
        categoryRepository.save(c);
        categoryId = c.getId();
        adminToken = login("admin@quickbite.local","Admin@123");
        // create normal user via register endpoint
    String regBody = objectMapper.writeValueAsString(new com.quickbite.security.dto.RegisterRequest("user1@example.com","Pass@123","User One"));
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(regBody))
                .andExpect(status().isOk());
        userToken = login("user1@example.com","Pass@123");
    }

    private String login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(new com.quickbite.security.dto.LoginRequest(email,password));
        String json = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    @Test
    void unauthorizedCreateProductShould401() throws Exception {
    CreateProductRequest req = new CreateProductRequest("P1","Desc", BigDecimal.valueOf(10), categoryId, null, 10);
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonAdminCreateProductShould403() throws Exception {
    CreateProductRequest req = new CreateProductRequest("P2","Desc", BigDecimal.valueOf(12), categoryId, null, 10);
        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization","Bearer " + userToken)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    void notFoundProductShould404() throws Exception {
        mockMvc.perform(get("/products/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void notFoundCategoryShould404() throws Exception {
        mockMvc.perform(get("/categories/999999"))
                .andExpect(status().isNotFound());
    }
}
