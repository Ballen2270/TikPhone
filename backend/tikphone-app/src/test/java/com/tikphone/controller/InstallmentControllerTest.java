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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = com.tikphone.TikPhoneApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Installment Controller Integration Tests")
class InstallmentControllerTest extends BaseControllerTest {

    private static Long createdContractId;

    @Test
    @Order(1)
    @DisplayName("Create installment contract returns 200")
    void create_success() throws Exception {
        // Create a customer and order first
        String phone = "+234" + UUID.randomUUID().toString().substring(0, 10);
        String customerBody = """
            {
                "customerName": "Installment Test Customer",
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

        String orderBody = """
            {
                "customerId": %d,
                "modelName": "iPhone 15",
                "imei": "%s",
                "totalAmount": 150000,
                "paymentType": 2,
                "salesUserId": 1,
                "orgId": 1
            }
            """.formatted(customerId, UUID.randomUUID().toString().substring(0, 15));

        var orderResult = mockMvc.perform(post("/api/v1/orders")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(orderBody))
                .andExpect(status().isOk())
                .andReturn();
        Long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).at("/data/id").asLong();

        // Create installment contract
        String body = """
            {
                "orderId": %d,
                "customerId": %d,
                "modelName": "iPhone 15",
                "totalAmount": 150000,
                "downPayment": 30000,
                "remainingAmount": 120000,
                "terms": 6,
                "monthlyPayment": 20000,
                "orgId": 1
            }
            """.formatted(orderId, customerId);

        var result = mockMvc.perform(post("/api/v1/installments")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.contractNo").isNotEmpty())
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.paidAmount").value(0))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        createdContractId = objectMapper.readTree(response).at("/data/id").asLong();
    }

    @Test
    @Order(2)
    @DisplayName("Get contract detail returns 200")
    void getDetail_success() throws Exception {
        mockMvc.perform(get("/api/v1/installments/" + createdContractId)
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(createdContractId))
                .andExpect(jsonPath("$.data.contractNo").isNotEmpty());
    }

    @Test
    @Order(3)
    @DisplayName("Get payment schedule returns 200 with generated payments")
    void getPayments_success() throws Exception {
        mockMvc.perform(get("/api/v1/installments/" + createdContractId + "/payments")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(6));
    }

    @Test
    @Order(4)
    @DisplayName("Record a payment returns 200")
    void recordPayment_success() throws Exception {
        String body = """
            {
                "periodNumber": 1,
                "amount": 20000,
                "paymentMethod": "CASH"
            }
            """;

        mockMvc.perform(post("/api/v1/installments/" + createdContractId + "/payments")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(5)
    @DisplayName("List installment contracts returns 200")
    void list_success() throws Exception {
        mockMvc.perform(get("/api/v1/installments")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray())
                .andExpect(jsonPath("$.data.total").isNumber());
    }
}
