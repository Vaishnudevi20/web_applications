package com.quickbite.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.category.Category;
import com.quickbite.category.CategoryRepository;
import com.quickbite.order.dto.CreateOrderRequest.OrderItemRequest;
import com.quickbite.order.dto.CreateOrderRequest;
import com.quickbite.product.dto.CreateProductRequest;
import com.quickbite.product.dto.UpdateProductRequest;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductInventoryIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CategoryRepository categoryRepository;

    String adminToken;
    Long categoryId;
    Long productId;

    @BeforeEach
    void setup() throws Exception {
        Category c = Category.builder().name("InvCat").active(true).build();
        categoryRepository.save(c);
        categoryId = c.getId();
        adminToken = loginAdmin();
        CreateProductRequest req = new CreateProductRequest("Inventory Test","desc", BigDecimal.valueOf(50), categoryId, null, 10);
        String createdJson = mockMvc.perform(post("/products")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        productId = objectMapper.readTree(createdJson).get("id").asLong();
    }

    private String loginAdmin() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest("admin@quickbite.local", "Admin@123"));
        String json = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    @Test
    void updateStock() throws Exception {
        UpdateProductRequest update = new UpdateProductRequest("Inventory Test","desc", BigDecimal.valueOf(60), categoryId, null, true, 15);
        mockMvc.perform(put("/products/"+productId)
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk());
        String adminJson = mockMvc.perform(get("/products/admin/"+productId)
                .header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(adminJson);
        assertThat(node.get("stock").asInt()).isEqualTo(15);
    }

    @Test
    void orderConsumesStockAndPreventsOversell() throws Exception {
        // place valid order of quantity 3
        CreateOrderRequest orderReq = new CreateOrderRequest(List.of(new OrderItemRequest(productId,3)));
        mockMvc.perform(post("/orders")
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isOk());
        // fetch admin product to verify stock = 7
        String adminJson = mockMvc.perform(get("/products/admin/"+productId)
                .header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(adminJson).get("stock").asInt()).isEqualTo(7);
        // attempt oversell quantity 20
        CreateOrderRequest badOrder = new CreateOrderRequest(List.of(new OrderItemRequest(productId,20)));
        mockMvc.perform(post("/orders")
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(badOrder)))
                .andExpect(status().isBadRequest());
    }
}
