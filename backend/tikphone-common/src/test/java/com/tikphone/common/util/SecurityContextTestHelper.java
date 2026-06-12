package com.tikphone.common.util;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Test helper for setting up SecurityContext to mimic JwtAuthenticationFilter behavior
 */
public class SecurityContextTestHelper {

    public static void setupSecurityContext(Long userId, String username, Long orgId, String roleCodes) {
        List<SimpleGrantedAuthority> authorities = Stream.of(roleCodes.split(","))
                .filter(StringUtils::hasText)
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.trim()))
                .toList();

        Map<String, Object> details = new HashMap<>();
        details.put("userId", userId);
        details.put("orgId", orgId);
        details.put("roleCodes", roleCodes);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(username, null, authorities);
        auth.setDetails(details);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    public static void setupAsBoss(Long userId, Long orgId) {
        setupSecurityContext(userId, "admin", orgId, "BOSS");
    }

    public static void setupAsSales(Long userId, Long orgId) {
        setupSecurityContext(userId, "sales", orgId, "SALES");
    }

    public static void setupAsStoreManager(Long userId, Long orgId) {
        setupSecurityContext(userId, "manager", orgId, "STORE_MANAGER");
    }

    public static void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
}
