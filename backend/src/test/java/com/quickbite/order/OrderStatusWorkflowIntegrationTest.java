package com.quickbite.order;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.category.Category;
import com.quickbite.category.CategoryRepository;
import com.quickbite.order.dto.CreateOrderRequest.OrderItemRequest;
import com.quickbite.order.dto.CreateOrderRequest;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderStatusWorkflowIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired CategoryRepository categoryRepository;

    String adminToken;
    Long orderId;

    @BeforeEach
    void setup() throws Exception {
        adminToken = loginAdmin();
        // create category + product
        Category c = Category.builder().name("StatusCat").active(true).build();
        categoryRepository.save(c);
        Long categoryId = c.getId();
        var createProduct = new CreateProductRequest("StatusProd","desc", BigDecimal.valueOf(25), categoryId, null, 50);
        mockMvc.perform(post("/products")
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createProduct)))
                .andExpect(status().isOk());
        // create order
    var orderReq = new CreateOrderRequest(List.of(new OrderItemRequest(1L,2)));
        String json = mockMvc.perform(post("/orders")
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        orderId = objectMapper.readTree(json).get("id").asLong();
    }

    private String loginAdmin() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest("admin@quickbite.local", "Admin@123"));
        String json = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    @Test
    void validWorkflow() throws Exception {
        // NEW -> PREPARING
        updateStatus("PREPARING");
        // PREPARING -> DISPATCHED
        updateStatus("DISPATCHED");
        // DISPATCHED -> DELIVERED
        updateStatus("DELIVERED");
    }

    @Test
    void invalidJumpFails() throws Exception {
        updateStatusExpectingBadRequest("DISPATCHED");
    }

    @Test
    void cancelFromPreparing() throws Exception {
        updateStatus("PREPARING");
        updateStatus("CANCELED");
    }

    private void updateStatus(String newStatus) throws Exception {
        String json = mockMvc.perform(put("/orders/"+orderId+"/status")
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\""+newStatus+"\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(json);
        assertThat(node.get("status").asText()).isEqualTo(newStatus);
    }

    private void updateStatusExpectingBadRequest(String newStatus) throws Exception {
        mockMvc.perform(put("/orders/"+orderId+"/status")
                .header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\""+newStatus+"\"}"))
                .andExpect(status().isBadRequest());
    }
}
