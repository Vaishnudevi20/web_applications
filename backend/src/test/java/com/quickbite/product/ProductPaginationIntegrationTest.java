package com.quickbite.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.category.Category;
import com.quickbite.category.CategoryRepository;
import com.quickbite.product.dto.CreateProductRequest;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductPaginationIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CategoryRepository categoryRepository;

    String adminToken;
    Long categoryId;

    @BeforeEach
    void setup() throws Exception {
        Category c = Category.builder().name("PagedCat").active(true).build();
        categoryRepository.save(c);
        categoryId = c.getId();
        adminToken = loginAdmin();
        // seed products with varying names & prices
    List<CreateProductRequest> reqs = new ArrayList<>();
    reqs.add(new CreateProductRequest("Alpha","d", BigDecimal.valueOf(5), categoryId, null, 10));
    reqs.add(new CreateProductRequest("Echo","d", BigDecimal.valueOf(25), categoryId, null, 10));
    reqs.add(new CreateProductRequest("Charlie","d", BigDecimal.valueOf(15), categoryId, null, 10));
    reqs.add(new CreateProductRequest("Bravo","d", BigDecimal.valueOf(10), categoryId, null, 10));
    reqs.add(new CreateProductRequest("Delta","d", BigDecimal.valueOf(20), categoryId, null, 10));
        for (CreateProductRequest r : reqs) {
            mockMvc.perform(post("/products")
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
    void sortByPriceDesc() throws Exception {
        String json = mockMvc.perform(get("/products")
                .param("sort","price")
                .param("dir","desc")
                .param("size","3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        List<BigDecimal> prices = new ArrayList<>();
        root.get("content").forEach(n -> prices.add(BigDecimal.valueOf(n.get("price").asDouble())));
        assertThat(prices).isSortedAccordingTo((a,b) -> b.compareTo(a));
    }

    @Test
    void invalidSortFallsBackToNameAsc() throws Exception {
        String json = mockMvc.perform(get("/products")
                .param("sort","hackField")
                .param("size","10"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        List<String> names = new ArrayList<>();
        root.get("content").forEach(n -> names.add(n.get("name").asText()));
        // names should be sorted ascending by name due to fallback
        List<String> sorted = new ArrayList<>(names);
        sorted.sort(String::compareToIgnoreCase);
        assertThat(names).isEqualTo(sorted);
    }

    @Test
    void sortByCreatedAtAscAndDesc() throws Exception {
        // Ascending (default dir) should have earliest created first
        String ascJson = mockMvc.perform(get("/products")
                .param("sort","createdAt")
                .param("size","5"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode ascRoot = objectMapper.readTree(ascJson);
        List<String> ascOrder = new ArrayList<>();
        ascRoot.get("content").forEach(n -> ascOrder.add(n.get("id").asText()));

        // Descending should reverse the order of ids (since creations done sequentially)
        String descJson = mockMvc.perform(get("/products")
                .param("sort","createdAt")
                .param("dir","desc")
                .param("size","5"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode descRoot = objectMapper.readTree(descJson);
        List<String> descOrder = new ArrayList<>();
        descRoot.get("content").forEach(n -> descOrder.add(n.get("id").asText()));

        List<String> reversedAsc = new ArrayList<>(ascOrder);
        java.util.Collections.reverse(reversedAsc);
        assertThat(descOrder).isEqualTo(reversedAsc);
    }
}
