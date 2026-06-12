package com.tikphone.security;

import com.tikphone.common.utils.JwtUtil;
import com.tikphone.common.utils.RedisUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * JWT Authentication Filter - validates token on every request
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final RedisUtil redisUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = extractToken(request);
        if (token != null && jwtUtil.validateToken(token)) {
            // Check if token is still valid in Redis (not logged out)
            String storedUserId = redisUtil.getTokenUserId(token);
            if (storedUserId != null) {
                Claims claims = jwtUtil.parseToken(token);
                String username = claims.getSubject();
                Long userId = claims.get("userId", Long.class);
                Long orgId = claims.get("orgId", Long.class);
                String roleCodes = claims.get("roleCodes", String.class);

                // Build authorities from role codes
                List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                if (StringUtils.hasText(roleCodes)) {
                    authorities.addAll(Stream.of(roleCodes.split(","))
                            .filter(StringUtils::hasText)
                            .map(role -> new SimpleGrantedAuthority("ROLE_" + role.trim()))
                            .toList());
                }

                // Load permission authorities from Redis cache
                String permStr = redisUtil.get(RedisUtil.PERM_PREFIX + userId);
                if (StringUtils.hasText(permStr)) {
                    authorities.addAll(Stream.of(permStr.split(","))
                            .filter(StringUtils::hasText)
                            .map(SimpleGrantedAuthority::new)
                            .toList());
                }

                // Store extra info in details map for SecurityUtil access
                Map<String, Object> details = new HashMap<>();
                details.put("userId", userId);
                details.put("orgId", orgId);
                details.put("roleCodes", roleCodes);

                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(username, null, authorities);
                auth.setDetails(details);
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        filterChain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
