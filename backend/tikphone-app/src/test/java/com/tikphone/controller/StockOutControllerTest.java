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
@DisplayName("StockOut Controller Integration Tests")
class StockOutControllerTest extends BaseControllerTest {

    private static Long phoneStockId;
    private static String imei = UUID.randomUUID().toString().replace("-", "").substring(0, 15);

    @Test
    @Order(1)
    @DisplayName("Setup: create phone stock for stock-out tests")
    void setup_createPhoneStock() throws Exception {
        String body = """
            {
                "imei": "%s",
                "brand": "Apple",
                "model": "iPhone 14",
                "color": "Blue",
                "storage": "64GB",
                "purchaseCost": 60000,
                "orgId": 1
            }
            """.formatted(imei);

        var result = mockMvc.perform(post("/api/v1/phone-stock")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andReturn();

        phoneStockId = objectMapper.readTree(result.getResponse().getContentAsString()).at("/data/id").asLong();
    }

    @Test
    @Order(2)
    @DisplayName("Create sale stock-out (outType=1) returns 200 and updates phone status to 3")
    void create_saleOut() throws Exception {
        String body = """
            {
                "phoneStockId": %d,
                "imei": "%s",
                "brand": "Apple",
                "model": "iPhone 14",
                "outType": 1,
                "orgId": 1
            }
            """.formatted(phoneStockId, imei);

        mockMvc.perform(post("/api/v1/stock-out")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.stockOutNo").isNotEmpty());

        // Verify phone stock status is now 3 (Sold)
        mockMvc.perform(get("/api/v1/phone-stock/imei/" + imei)
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(3));
    }

    @Test
    @Order(3)
    @DisplayName("Setup: create another phone stock for transfer test")
    void setup_createPhoneStockForTransfer() throws Exception {
        String transferImei = UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        String body = """
            {
                "imei": "%s",
                "brand": "Google",
                "model": "Pixel 8",
                "color": "Green",
                "storage": "128GB",
                "purchaseCost": 70000,
                "orgId": 1
            }
            """.formatted(transferImei);

        var result = mockMvc.perform(post("/api/v1/phone-stock")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andReturn();

        Long transferStockId = objectMapper.readTree(result.getResponse().getContentAsString()).at("/data/id").asLong();

        // Create transfer out
        String transferBody = """
            {
                "phoneStockId": %d,
                "imei": "%s",
                "brand": "Google",
                "model": "Pixel 8",
                "outType": 2,
                "targetOrgId": 2,
                "orgId": 1
            }
            """.formatted(transferStockId, transferImei);

        mockMvc.perform(post("/api/v1/stock-out")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(transferBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.stockOutNo").isNotEmpty());
    }

    @Test
    @Order(4)
    @DisplayName("List stock-out records returns 200")
    void list_success() throws Exception {
        mockMvc.perform(get("/api/v1/stock-out")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray())
                .andExpect(jsonPath("$.data.total").isNumber());
    }
}
