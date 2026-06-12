package com.tikphone.controller;

import com.tikphone.BaseControllerTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = com.tikphone.TikPhoneApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Dashboard Controller Integration Tests")
class DashboardControllerTest extends BaseControllerTest {

    @Test
    @DisplayName("Get KPI summary returns 200 with all metrics")
    void summary_success() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.newCustomers").isNumber())
                .andExpect(jsonPath("$.data.contactedCustomers").isNumber())
                .andExpect(jsonPath("$.data.uncontactedCustomers").isNumber())
                .andExpect(jsonPath("$.data.followUpCustomers").isNumber())
                .andExpect(jsonPath("$.data.appointmentCustomers").isNumber())
                .andExpect(jsonPath("$.data.closedOrders").isNumber())
                .andExpect(jsonPath("$.data.salesAmount").isNumber())
                .andExpect(jsonPath("$.data.totalCustomers").isNumber())
                .andExpect(jsonPath("$.data.statusDistribution").isMap())
                .andExpect(jsonPath("$.data.levelDistribution").isMap())
                .andExpect(jsonPath("$.data.sourceDistribution").isMap());
    }

    @Test
    @DisplayName("Get sales trends returns 200 with daily data")
    void trends_success() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/trends")
                .header("Authorization", authHeader(bossToken))
                .param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(7))
                .andExpect(jsonPath("$.data[0].date").isNotEmpty())
                .andExpect(jsonPath("$.data[0].newCustomers").isNumber())
                .andExpect(jsonPath("$.data[0].salesAmount").isNumber());
    }

    @Test
    @DisplayName("Get sales ranking returns 200 with ranking list")
    void salesRanking_success() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/sales-ranking")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @DisplayName("Get customer source stats returns 200")
    void sourceStats_success() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/source-stats")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.byPlatform").isMap());
    }

    @Test
    @DisplayName("Get sales funnel returns 200 with funnel stages")
    void funnel_success() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/funnel")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(8))
                .andExpect(jsonPath("$.data[0].name").value("新客户"))
                .andExpect(jsonPath("$.data[0].status").value(1))
                .andExpect(jsonPath("$.data[0].count").isNumber());
    }
}
