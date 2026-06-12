package com.tikphone.system.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.SecurityUtil;
import com.tikphone.system.dto.LoginDTO;
import com.tikphone.system.dto.RefreshTokenDTO;
import com.tikphone.system.service.AuthService;
import com.tikphone.system.vo.CurrentUserVO;
import com.tikphone.system.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Authentication", description = "Login, logout, token management")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController extends BaseController {

    private final AuthService authService;

    @Operation(summary = "Login")
    @PostMapping("/login")
    public R<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return R.ok(authService.login(dto));
    }

    @Operation(summary = "Logout")
    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        String token = extractToken(request);
        authService.logout(token);
        return R.ok();
    }

    @Operation(summary = "Get current user info")
    @GetMapping("/current-user")
    public R<CurrentUserVO> currentUser() {
        return R.ok(authService.getCurrentUser(getCurrentUserId()));
    }

    @Operation(summary = "Refresh access token using refresh token")
    @PostMapping("/refresh")
    public R<LoginVO> refresh(@Valid @RequestBody RefreshTokenDTO dto) {
        return R.ok(authService.refreshByRefreshToken(dto.getRefreshToken()));
    }

    @Operation(summary = "Change password")
    @PutMapping("/password")
    public R<Void> changePassword(@RequestParam String oldPassword, @RequestParam String newPassword) {
        // TODO: Implement password change - validate old password, encode and save new password
        return R.fail(501, "Not implemented");
    }

    private String extractToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (bearer != null && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }
}
