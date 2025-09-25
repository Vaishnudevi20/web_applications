package com.quickbite.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.category.CategoryRepository;
import com.quickbite.category.Category;
import com.quickbite.category.dto.CreateCategoryRequest;
import com.quickbite.product.dto.CreateProductRequest;
import com.quickbite.product.dto.UpdateProductRequest;
import com.quickbite.security.dto.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class ProductCrudIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CategoryRepository categoryRepository;

    private String adminToken;
    private Long categoryId;

    @BeforeEach
    void setup(@Autowired com.quickbite.user.UserRepository userRepository,
               @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder) {
        // Ensure category exists
        Category c = Category.builder().name("Snacks").active(true).build();
        categoryRepository.save(c);
        categoryId = c.getId();
    }

    private String loginAdmin() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest("admin@quickbite.local", "Admin@123"));
        String json = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    @Test
    void fullProductCrudFlow() throws Exception {
        adminToken = loginAdmin();
        // Create product
        CreateProductRequest createReq = new CreateProductRequest("Chips", "Crispy", BigDecimal.valueOf(50), categoryId, null, 10);
        String createJson = objectMapper.writeValueAsString(createReq);
        String created = mockMvc.perform(post("/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getContentAsString();
        Long productId = objectMapper.readTree(created).get("id").asLong();

        // Update product
        UpdateProductRequest updateReq = new UpdateProductRequest("Chips Premium", "Crispy & Salted", BigDecimal.valueOf(55), categoryId, null, true, 20);
        mockMvc.perform(put("/products/" + productId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Chips Premium"));

        // Soft delete
        mockMvc.perform(delete("/products/" + productId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Should not appear in public list
        String listJson = mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andReturn().getResponse().getContentAsString();
        var root = objectMapper.readTree(listJson);
        String contentString = root.get("content").toString();
        assertThat(contentString).doesNotContain("Chips Premium");
    }
}
