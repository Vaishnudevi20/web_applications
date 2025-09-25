package com.quickbite.category;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.category.dto.CreateCategoryRequest;
import com.quickbite.security.dto.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CategoryPaginationIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    String adminToken;

    @BeforeEach
    void setup() throws Exception {
        adminToken = loginAdmin();
        // Seed categories
    List<CreateCategoryRequest> reqs = List.of(
        new CreateCategoryRequest("Bakery","desc"),
        new CreateCategoryRequest("Fruits","desc"),
        new CreateCategoryRequest("Dairy","desc"),
        new CreateCategoryRequest("Meat","desc"),
        new CreateCategoryRequest("Snacks","desc")
    );
        for (CreateCategoryRequest r : reqs) {
            mockMvc.perform(post("/categories")
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(r)))
                .andExpect(status().isOk());
        }
    }

    private String loginAdmin() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest("admin@quickbite.local", "Admin@123"));
        String json = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    @Test
    void pageDefaultSortedByNameAsc() throws Exception {
        String json = mockMvc.perform(get("/categories/paged")
                .param("size","3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        List<String> names = new ArrayList<>();
        root.get("content").forEach(n -> names.add(n.get("name").asText()));
        List<String> sorted = new ArrayList<>(names);
        sorted.sort(String::compareToIgnoreCase);
        assertThat(names).isEqualTo(sorted);
    }

    @Test
    void sortByNameDesc() throws Exception {
        String json = mockMvc.perform(get("/categories/paged")
                .param("sort","name")
                .param("dir","desc")
                .param("size","10"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        List<String> names = new ArrayList<>();
        root.get("content").forEach(n -> names.add(n.get("name").asText()));
        List<String> descSorted = new ArrayList<>(names);
        descSorted.sort((a,b) -> b.compareToIgnoreCase(a));
        assertThat(names).isEqualTo(descSorted);
    }

    @Test
    void invalidSortFallsBackToName() throws Exception {
        String json = mockMvc.perform(get("/categories/paged")
                .param("sort","hackField"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        List<String> names = new ArrayList<>();
        root.get("content").forEach(n -> names.add(n.get("name").asText()));
        List<String> sorted = new ArrayList<>(names);
        sorted.sort(String::compareToIgnoreCase);
        assertThat(names).isEqualTo(sorted);
    }

    @Test
    void pageBoundsValidation() throws Exception {
        mockMvc.perform(get("/categories/paged")
                .param("page","-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/categories/paged")
                .param("size","0"))
                .andExpect(status().isBadRequest());
    }
}
