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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = com.tikphone.TikPhoneApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Dict Controller Integration Tests")
class DictControllerTest extends BaseControllerTest {

    private static Long createdDictId;

    @Test
    @Order(1)
    @DisplayName("List dictionaries by type returns 200 with list")
    void listByType_success() throws Exception {
        mockMvc.perform(get("/api/v1/dicts")
                .header("Authorization", authHeader(bossToken))
                .param("type", "customer_source"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].dictType").value("customer_source"));
    }

    @Test
    @Order(2)
    @DisplayName("Create dictionary entry returns 200")
    void create_success() throws Exception {
        String body = """
            {
                "dictType": "test_type",
                "dictLabel": "Test Label",
                "dictValue": "test_value",
                "sortOrder": 1,
                "status": 1
            }
            """;

        var result = mockMvc.perform(post("/api/v1/dicts")
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.dictType").value("test_type"))
                .andExpect(jsonPath("$.data.dictLabel").value("Test Label"))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        createdDictId = objectMapper.readTree(response).at("/data/id").asLong();
    }

    @Test
    @Order(3)
    @DisplayName("Update dictionary entry returns 200")
    void update_success() throws Exception {
        String body = """
            {
                "dictLabel": "Updated Label",
                "dictValue": "updated_value",
                "sortOrder": 2,
                "status": 1
            }
            """;

        mockMvc.perform(put("/api/v1/dicts/" + createdDictId)
                .header("Authorization", authHeader(bossToken))
                .contentType("application/json")
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.dictLabel").value("Updated Label"));
    }

    @Test
    @Order(4)
    @DisplayName("Delete dictionary entry returns 200")
    void delete_success() throws Exception {
        mockMvc.perform(delete("/api/v1/dicts/" + createdDictId)
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
