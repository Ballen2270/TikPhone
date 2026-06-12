package com.tikphone;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest(classes = TikPhoneApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Controller integration test base class")
public abstract class BaseControllerTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected static String bossToken;

    @BeforeAll
    static void loginForTokens(@Autowired MockMvc mockMvc, @Autowired ObjectMapper objectMapper) throws Exception {
        // Login as admin (BOSS role from seed data)
        String loginBody = """
            {"username":"admin","password":"admin123"}
            """;
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType("application/json")
                .content(loginBody))
                .andReturn();
        String response = result.getResponse().getContentAsString();
        // Extract token from {"code":200,"data":{"accessToken":"xxx",...}}
        bossToken = objectMapper.readTree(response).at("/data/accessToken").asText();
    }

    protected String authHeader(String token) {
        return "Bearer " + token;
    }
}
