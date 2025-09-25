package com.quickbite.review;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.category.Category;
import com.quickbite.category.CategoryRepository;
import com.quickbite.product.dto.CreateProductRequest;
import com.quickbite.review.dto.CreateReviewRequest;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReviewHelpfulAndAverageIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CategoryRepository categoryRepository;

    String adminToken;
    Long productId;
    Long review1Id;
    Long review2Id;

    @BeforeEach
    void setup() throws Exception {
        adminToken = loginAdmin();
        Category c = Category.builder().name("RevCat").active(true).build();
        categoryRepository.save(c);
        Long categoryId = c.getId();
        var prodReq = new CreateProductRequest("RevProd","p", BigDecimal.valueOf(20), categoryId, null, 5);
        mockMvc.perform(post("/products")
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isOk());
        // product id assumed 1 if isolated, otherwise fetch via list
        String prodList = mockMvc.perform(get("/products")
                .param("q","revprod"))
                .andReturn().getResponse().getContentAsString();
        JsonNode prodRoot = objectMapper.readTree(prodList);
        productId = prodRoot.get("content").get(0).get("id").asLong();

        review1Id = createAndApproveReview(productId, 4, "good");
        review2Id = createAndApproveReview(productId, 2, "ok");
    }

    private Long createAndApproveReview(Long productId, int rating, String comment) throws Exception {
        var create = new CreateReviewRequest(productId, rating, comment);
        String rJson = mockMvc.perform(post("/reviews")
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long id = objectMapper.readTree(rJson).get("id").asLong();
        mockMvc.perform(post("/reviews/admin/"+id+"/approve")
                .header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk());
        return id;
    }

    private String loginAdmin() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest("admin@quickbite.local", "Admin@123"));
        String json = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    @Test
    void averageRatingAndHelpfulVotes() throws Exception {
        // average should be (4+2)/2 = 3.0
        String avgStr = mockMvc.perform(get("/reviews/product/"+productId+"/average"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        double avg = Double.parseDouble(avgStr);
        assertThat(avg).isEqualTo(3.0);

        // mark helpful on first review
        mockMvc.perform(post("/reviews/"+review1Id+"/helpful")
                .header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk());
        // idempotent second call
        mockMvc.perform(post("/reviews/"+review1Id+"/helpful")
                .header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk());
        String rJson = mockMvc.perform(get("/reviews/product/"+productId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode arr = objectMapper.readTree(rJson);
        JsonNode first = arr.get(0);
        assertThat(first.get("helpfulVotes").asInt()).isEqualTo(1);
    }
}
