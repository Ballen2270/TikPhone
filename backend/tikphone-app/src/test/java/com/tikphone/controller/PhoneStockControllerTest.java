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
@DisplayName("PhoneStock Controller Integration Tests")
class PhoneStockControllerTest extends BaseControllerTest {

    private static String testImei = UUID.randomUUID().toString().replace("-", "").substring(0, 15);
    private static Long createdStockId;

    @Test
    @Order(1)
    @DisplayName("Add phone to inventory returns 200")
    void add_success() throws Exception {
        String body = """
            {
                "imei": "%s",
                "brand": "Apple",
                "model": "iPhone 15",
                "color": "Black",
                "storage": "128GB",
                "purchaseCost": 100000,
                "salePrice": 150000,
                "orgId": 1
            }
            """.formatted(testImei);

        var result = mockMvc.perform(post("/api/v1/phone-stock")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.imei").value(testImei))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        createdStockId = objectMapper.readTree(response).at("/data/id").asLong();
    }

    @Test
    @Order(2)
    @DisplayName("List phone stock returns 200 with paginated result")
    void list_success() throws Exception {
        mockMvc.perform(get("/api/v1/phone-stock")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray())
                .andExpect(jsonPath("$.data.total").isNumber());
    }

    @Test
    @Order(3)
    @DisplayName("Get phone by IMEI returns 200")
    void getByImei_success() throws Exception {
        mockMvc.perform(get("/api/v1/phone-stock/imei/" + testImei)
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.imei").value(testImei))
                .andExpect(jsonPath("$.data.brand").value("Apple"));
    }

    @Test
    @Order(4)
    @DisplayName("Get inventory stats returns 200 with counts")
    void stats_success() throws Exception {
        mockMvc.perform(get("/api/v1/phone-stock/stats")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").isNumber())
                .andExpect(jsonPath("$.data.inStock").isNumber())
                .andExpect(jsonPath("$.data.reserved").isNumber())
                .andExpect(jsonPath("$.data.sold").isNumber());
    }
}
