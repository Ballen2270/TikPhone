package com.tikphone.common.utils;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Security context utility - get current user info from JWT
 */
public class SecurityUtil {

    public static Long getCurrentUserId() {
        return getLongClaim("userId");
    }

    public static Long getCurrentOrgId() {
        return getLongClaim("orgId");
    }

    public static String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getName() != null) {
            return auth.getName();
        }
        return null;
    }

    private static Long getLongClaim(String key) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getDetails() instanceof java.util.Map<?, ?> details) {
            Object val = details.get(key);
            if (val instanceof Number num) return num.longValue();
        }
        return null;
    }

    public static boolean isBoss() {
        return hasRole("BOSS");
    }

    public static boolean isStoreManager() {
        return hasRole("STORE_MANAGER");
    }

    public static boolean hasRole(String roleCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + roleCode));
    }
}
