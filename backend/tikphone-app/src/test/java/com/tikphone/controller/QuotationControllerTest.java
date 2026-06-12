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
@DisplayName("Quotation Controller Integration Tests")
class QuotationControllerTest extends BaseControllerTest {

    private static Long createdQuotationId;

    @Test
    @Order(1)
    @DisplayName("Create quotation returns 200 with quotationNo generated")
    void create_success() throws Exception {
        // First create a customer for the quotation
        String phone = "+234" + UUID.randomUUID().toString().substring(0, 10);
        String customerBody = """
            {
                "customerName": "Quotation Test Customer",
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
                "modelName": "iPhone 15 Pro",
                "quotedPrice": 180000,
                "paymentType": 1,
                "validUntil": "2026-07-01 00:00:00",
                "orgId": 1
            }
            """.formatted(customerId);

        var result = mockMvc.perform(post("/api/v1/quotations")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.quotationNo").isNotEmpty())
                .andExpect(jsonPath("$.data.status").value(1))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        createdQuotationId = objectMapper.readTree(response).at("/data/id").asLong();
    }

    @Test
    @Order(2)
    @DisplayName("List quotations returns 200 with paginated result")
    void list_success() throws Exception {
        mockMvc.perform(get("/api/v1/quotations")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray())
                .andExpect(jsonPath("$.data.total").isNumber());
    }

    @Test
    @Order(3)
    @DisplayName("Update quotation status returns 200")
    void updateStatus_success() throws Exception {
        mockMvc.perform(put("/api/v1/quotations/" + createdQuotationId + "/status")
                .header("Authorization", authHeader(bossToken))
                .param("status", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
