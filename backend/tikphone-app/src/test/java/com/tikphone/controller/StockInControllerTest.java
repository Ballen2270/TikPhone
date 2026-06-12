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
@DisplayName("StockIn Controller Integration Tests")
class StockInControllerTest extends BaseControllerTest {

    private static String testImei = UUID.randomUUID().toString().replace("-", "").substring(0, 15);

    @Test
    @Order(1)
    @DisplayName("Create stock-in record returns 200 and creates phone_stock too")
    void create_success() throws Exception {
        String body = """
            {
                "imei": "%s",
                "brand": "Samsung",
                "model": "Galaxy S24",
                "color": "White",
                "storage": "256GB",
                "batteryHealth": 100,
                "purchaseCost": 80000,
                "supplier": "Test Supplier",
                "orgId": 1
            }
            """.formatted(testImei);

        mockMvc.perform(post("/api/v1/stock-in")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.stockInNo").isNotEmpty())
                .andExpect(jsonPath("$.data.imei").value(testImei))
                .andExpect(jsonPath("$.data.phoneStockId").isNotEmpty());

        // Verify phone_stock was also created
        mockMvc.perform(get("/api/v1/phone-stock/imei/" + testImei)
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.brand").value("Samsung"))
                .andExpect(jsonPath("$.data.status").value(1));
    }

    @Test
    @Order(2)
    @DisplayName("List stock-in records returns 200")
    void list_success() throws Exception {
        mockMvc.perform(get("/api/v1/stock-in")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records").isArray())
                .andExpect(jsonPath("$.data.total").isNumber());
    }
}
