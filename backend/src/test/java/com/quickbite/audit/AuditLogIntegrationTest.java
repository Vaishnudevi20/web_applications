package com.quickbite.audit;

import com.fasterxml.jackson.databind.JsonNode;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditLogIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CategoryRepository categoryRepository;

    String adminToken;
    Long categoryId;

    @BeforeEach
    void setup() throws Exception {
        Category c = Category.builder().name("AuditCat").active(true).build();
        categoryRepository.save(c);
        categoryId = c.getId();
        adminToken = loginAdmin();
    }

    private String loginAdmin() throws Exception {
        String body = objectMapper.writeValueAsString(new com.quickbite.security.dto.LoginRequest("admin@quickbite.local","Admin@123"));
        String json = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    @Test
    void creatingProductProducesAuditLog() throws Exception {
    CreateProductRequest req = new CreateProductRequest("AProd","Desc", BigDecimal.valueOf(11), categoryId, null, 10);
        mockMvc.perform(post("/products")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists());

        // Query audit logs (page=0)
    String auditJson = mockMvc.perform(get("/admin/audit-logs")
        .param("entityType","Product")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(auditJson);
        assertThat(node.get("content").toString()).contains("Product");
    }
}
