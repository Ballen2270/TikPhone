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
@DisplayName("FollowUp Controller Integration Tests")
class FollowUpControllerTest extends BaseControllerTest {

    private static Long testCustomerId;

    @Test
    @Order(1)
    @DisplayName("Create a test customer for follow-up tests")
    void setup_createTestCustomer() throws Exception {
        String phone = "+234" + UUID.randomUUID().toString().substring(0, 10);
        String body = """
            {
                "customerName": "FollowUp Test Customer",
                "phone": "%s",
                "sourcePlatform": "TIKTOK",
                "orgId": 1
            }
            """.formatted(phone);

        var result = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andReturn();

        String response = result.getResponse().getContentAsString();
        testCustomerId = objectMapper.readTree(response).at("/data/id").asLong();
    }

    @Test
    @Order(2)
    @DisplayName("Create follow-up record returns 200")
    void create_success() throws Exception {
        String body = """
            {
                "customerId": %d,
                "followUpType": 1,
                "content": "Called customer to discuss iPhone 15",
                "executorId": 1
            }
            """.formatted(testCustomerId);

        mockMvc.perform(post("/api/v1/follow-ups")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content").value("Called customer to discuss iPhone 15"))
                .andExpect(jsonPath("$.data.customerId").value(testCustomerId));
    }

    @Test
    @Order(3)
    @DisplayName("List follow-up records returns 200 with paginated result")
    void list_success() throws Exception {
        mockMvc.perform(get("/api/v1/follow-ups")
                .header("Authorization", authHeader(bossToken))
                .param("customerId", String.valueOf(testCustomerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray())
                .andExpect(jsonPath("$.data.total").isNumber());
    }

    @Test
    @Order(4)
    @DisplayName("Get today's follow-up reminders returns 200")
    void reminders_success() throws Exception {
        mockMvc.perform(get("/api/v1/follow-ups/reminders")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray());
    }
}
