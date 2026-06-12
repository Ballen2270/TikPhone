package com.tikphone.controller;

import com.tikphone.BaseControllerTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = com.tikphone.TikPhoneApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Auth Controller Integration Tests")
class AuthControllerTest extends BaseControllerTest {

    @Test
    @DisplayName("Login with valid credentials returns 200 and accessToken")
    void login_success() throws Exception {
        String loginBody = """
            {"username":"admin","password":"admin123"}
            """;
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType("application/json")
                .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.expiresIn").value(1800))
                .andExpect(jsonPath("$.data.user.username").value("admin"));
    }

    @Test
    @DisplayName("Login with wrong password returns 400 with code 1001")
    void login_invalidCredentials() throws Exception {
        String loginBody = """
            {"username":"admin","password":"wrongpassword"}
            """;
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType("application/json")
                .content(loginBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));
    }

    @Test
    @DisplayName("Login with non-existent user returns 400 with code 1001")
    void login_userNotFound() throws Exception {
        String loginBody = """
            {"username":"nonexistent","password":"anypassword"}
            """;
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType("application/json")
                .content(loginBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));
    }

    @Test
    @DisplayName("Get current user with valid token returns user info")
    void currentUser_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/auth/current-user")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.roleCodes").isArray());
    }

    @Test
    @DisplayName("Refresh token returns new tokens")
    void refresh_success() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                .header("Authorization", authHeader(bossToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty());
    }

    @Test
    @DisplayName("Logout succeeds and subsequent requests are unauthorized")
    void logout_success() throws Exception {
        // First login to get a fresh token to logout
        String loginBody = """
            {"username":"admin","password":"admin123"}
            """;
        var loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType("application/json")
                .content(loginBody))
                .andReturn();
        String response = loginResult.getResponse().getContentAsString();
        String freshToken = objectMapper.readTree(response).at("/data/accessToken").asText();

        // Logout with the fresh token
        mockMvc.perform(post("/api/v1/auth/logout")
                .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // Subsequent request with the logged-out token should return error
        // Since /auth/** is permitAll, the controller handles it and returns 400 with UNAUTHORIZED code
        mockMvc.perform(get("/api/v1/auth/current-user")
                .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isBadRequest());
    }
}
