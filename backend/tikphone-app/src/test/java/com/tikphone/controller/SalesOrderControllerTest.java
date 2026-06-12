package com.tikphone.controller;

import com.tikphone.BaseControllerTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = com.tikphone.TikPhoneApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("SalesOrder Controller Integration Tests")
class SalesOrderControllerTest extends BaseControllerTest {

    private static Long createdOrderId;

    @Test
    @Order(1)
    @DisplayName("Create sales order returns 200 with orderNo generated")
    void create_success() throws Exception {
        // First create a customer
        String phone = "+234" + UUID.randomUUID().toString().substring(0, 10);
        String customerBody = """
            {
                "customerName": "Order Test Customer",
                "phone": "%s",
                "sourcePlatform": "TIKTOK",
                "orgId": 1
            }
            """.formatted(phone);

        var custResult = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(customerBody))
                .andExpect(status().isOk())
                .andReturn();
        Long customerId = objectMapper.readTree(custResult.getResponse().getContentAsString()).at("/data/id").asLong();

        String body = """
            {
                "customerId": %d,
                "modelName": "iPhone 15",
                "imei": "%s",
                "totalAmount": 150000,
                "paymentType": 1,
                "salesUserId": 1,
                "orgId": 1
            }
            """.formatted(customerId, UUID.randomUUID().toString().substring(0, 15));

        var result = mockMvc.perform(post("/api/v1/orders")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.orderNo").isNotEmpty())
                .andExpect(jsonPath("$.data.status").value(1))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        createdOrderId = objectMapper.readTree(response).at("/data/id").asLong();
    }

    @Test
    @Order(2)
    @DisplayName("List sales orders returns 200 with paginated result")
    void list_success() throws Exception {
        mockMvc.perform(get("/api/v1/orders")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray())
                .andExpect(jsonPath("$.data.total").isNumber());
    }

    @Test
    @Order(3)
    @DisplayName("Update order status returns 200")
    void updateStatus_success() throws Exception {
        mockMvc.perform(put("/api/v1/orders/" + createdOrderId + "/status")
                .header("Authorization", authHeader(bossToken))
                .param("status", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
