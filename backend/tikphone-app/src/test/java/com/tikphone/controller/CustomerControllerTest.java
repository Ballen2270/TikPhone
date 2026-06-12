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
@DisplayName("Customer Controller Integration Tests")
class CustomerControllerTest extends BaseControllerTest {

    private static String createdCustomerPhone = "+234" + UUID.randomUUID().toString().substring(0, 10);
    private static Long createdCustomerId;

    @Test
    @Order(1)
    @DisplayName("List customers returns 200 with paginated result")
    void listCustomers_success() throws Exception {
        mockMvc.perform(get("/api/v1/customers")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray())
                .andExpect(jsonPath("$.data.total").isNumber());
    }

    @Test
    @Order(2)
    @DisplayName("Create customer with valid data returns 200 with customerNo generated")
    void createCustomer_success() throws Exception {
        String body = """
            {
                "customerName": "Test Customer",
                "phone": "%s",
                "sourcePlatform": "TIKTOK",
                "orgId": 1
            }
            """.formatted(createdCustomerPhone);

        var result = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.customerNo").isNotEmpty())
                .andExpect(jsonPath("$.data.customerStatus").value(1))
                .andExpect(jsonPath("$.data.customerLevel").value("C"))
                .andExpect(jsonPath("$.data.phone").value(createdCustomerPhone))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        createdCustomerId = objectMapper.readTree(response).at("/data/id").asLong();
    }

    @Test
    @Order(3)
    @DisplayName("Create customer with duplicate phone returns 400 with code 2002")
    void createCustomer_duplicatePhone() throws Exception {
        String body = """
            {
                "customerName": "Duplicate Customer",
                "phone": "%s",
                "sourcePlatform": "WHATSAPP",
                "orgId": 1
            }
            """.formatted(createdCustomerPhone);

        mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(2002));
    }

    @Test
    @Order(4)
    @DisplayName("Get customer detail returns 200 with customer data")
    void getDetail_success() throws Exception {
        mockMvc.perform(get("/api/v1/customers/" + createdCustomerId)
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(createdCustomerId))
                .andExpect(jsonPath("$.data.customerName").value("Test Customer"));
    }

    @Test
    @Order(5)
    @DisplayName("Update customer returns 200")
    void updateCustomer_success() throws Exception {
        String body = """
            {
                "customerName": "Updated Customer",
                "remark": "Updated via test"
            }
            """;

        mockMvc.perform(put("/api/v1/customers/" + createdCustomerId)
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.customerName").value("Updated Customer"));
    }

    @Test
    @Order(6)
    @DisplayName("Update customer status returns 200")
    void updateStatus_success() throws Exception {
        mockMvc.perform(put("/api/v1/customers/" + createdCustomerId + "/status")
                .header("Authorization", authHeader(bossToken))
                .param("status", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(7)
    @DisplayName("Update customer level returns 200")
    void updateLevel_success() throws Exception {
        mockMvc.perform(put("/api/v1/customers/" + createdCustomerId + "/level")
                .header("Authorization", authHeader(bossToken))
                .param("level", "A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(8)
    @DisplayName("Assign customer to user returns 200")
    void assignCustomer_success() throws Exception {
        mockMvc.perform(put("/api/v1/customers/" + createdCustomerId + "/assign")
                .header("Authorization", authHeader(bossToken))
                .param("userId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(9)
    @DisplayName("Reclaim customer to pool returns 200")
    void reclaimToPool_success() throws Exception {
        mockMvc.perform(post("/api/v1/customers/" + createdCustomerId + "/reclaim")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(10)
    @DisplayName("Get customer needs returns 200")
    void getNeeds_success() throws Exception {
        mockMvc.perform(get("/api/v1/customers/" + createdCustomerId + "/needs")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(11)
    @DisplayName("Upsert customer needs returns 200")
    void upsertNeeds_success() throws Exception {
        String body = """
            {
                "intendedModel": "iPhone 15 Pro",
                "intendedBrand": "Apple",
                "budgetMin": 100000,
                "budgetMax": 200000,
                "paymentType": 1
            }
            """;

        mockMvc.perform(put("/api/v1/customers/" + createdCustomerId + "/needs")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.intendedModel").value("iPhone 15 Pro"));
    }

    @Test
    @Order(12)
    @DisplayName("List public pool customers returns 200")
    void poolList_success() throws Exception {
        mockMvc.perform(get("/api/v1/customers/pool")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray());
    }
}
