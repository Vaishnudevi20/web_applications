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
class ProductSearchIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CategoryRepository categoryRepository;

    String adminToken;
    Long categoryId;

    @BeforeEach
    void setup() throws Exception {
        Category c = Category.builder().name("SearchCat").active(true).build();
        categoryRepository.save(c);
        categoryId = c.getId();
        adminToken = loginAdmin();
        // seed products
    List<CreateProductRequest> reqs = List.of(
        new CreateProductRequest("Red Apple","Fresh delicious fruit", BigDecimal.valueOf(5), categoryId, null, 10),
        new CreateProductRequest("Green Apple","Sour green variety", BigDecimal.valueOf(6), categoryId, null, 10),
        new CreateProductRequest("Almond Milk","Nut based milk alternative", BigDecimal.valueOf(15), categoryId, null, 10),
        new CreateProductRequest("Chocolate Bar","Dark cocoa snack", BigDecimal.valueOf(3), categoryId, null, 10),
        new CreateProductRequest("Apple Juice","Cold pressed apple beverage", BigDecimal.valueOf(8), categoryId, null, 10)
    );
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
    void searchByKeywordApple() throws Exception {
        String json = mockMvc.perform(get("/products")
                .param("q","apple")
                .param("size","20"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        List<String> names = new ArrayList<>();
        root.get("content").forEach(n -> names.add(n.get("name").asText()));
        assertThat(names).allMatch(n -> n.toLowerCase().contains("apple") || n.toLowerCase().contains("juice"));
        assertThat(root.get("totalElements").asInt()).isGreaterThan(0);
    }

    @Test
    void searchByPartialKeywordMilk() throws Exception {
        String json = mockMvc.perform(get("/products")
                .param("q","milk")
                .param("size","20"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        List<String> names = new ArrayList<>();
        root.get("content").forEach(n -> names.add(n.get("name").asText()));
        assertThat(names).anyMatch(n -> n.toLowerCase().contains("milk"));
    }

    @Test
    void searchEmptyResults() throws Exception {
        String json = mockMvc.perform(get("/products")
                .param("q","zzzzqwerty")
                .param("size","10"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        assertThat(root.get("content").size()).isEqualTo(0);
        assertThat(root.get("totalElements").asInt()).isEqualTo(0);
    }

    @Test
    void searchWithSortingPriceDesc() throws Exception {
        String json = mockMvc.perform(get("/products")
                .param("q","apple")
                .param("sort","price")
                .param("dir","desc"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        List<Double> prices = new ArrayList<>();
        root.get("content").forEach(n -> prices.add(n.get("price").asDouble()));
        List<Double> sorted = new ArrayList<>(prices);
        sorted.sort((a,b) -> Double.compare(b,a));
        assertThat(prices).isEqualTo(sorted);
    }
}
