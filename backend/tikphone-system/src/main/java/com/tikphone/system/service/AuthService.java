package com.tikphone.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.common.utils.JwtUtil;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.system.dto.LoginDTO;
import com.tikphone.system.entity.*;
import com.tikphone.system.mapper.*;
import com.tikphone.system.vo.CurrentUserVO;
import com.tikphone.system.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Authentication service - login, logout, token refresh, current user
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RedisUtil redisUtil;

    /**
     * Login
     */
    public LoginVO login(LoginDTO dto) {
        // Find user
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, dto.getUsername())
                        .eq(SysUser::getIsDeleted, 0)
        );
        if (user == null) {
            throw new BizException(ErrorCode.AUTH_LOGIN_FAILED);
        }

        // Check password
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException(ErrorCode.AUTH_LOGIN_FAILED);
        }

        // Check status
        if (user.getStatus() != 1) {
            throw new BizException(ErrorCode.AUTH_ACCOUNT_DISABLED);
        }

        // Get role codes
        List<SysUserRole> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getId())
        );
        List<Long> roleIds = userRoles.stream().map(SysUserRole::getRoleId).toList();
        String roleCodes = "";
        if (CollUtil.isNotEmpty(roleIds)) {
            List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
            roleCodes = roles.stream().map(SysRole::getRoleCode).collect(Collectors.joining(","));
        }

        // Generate tokens
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getOrgId(), roleCodes);
        String refreshToken = jwtUtil.generateRefreshToken(user.getId());

        // Store in Redis
        redisUtil.storeToken(accessToken, String.valueOf(user.getId()), 30);
        redisUtil.set(RedisUtil.REFRESH_PREFIX + user.getId(), refreshToken, 7, TimeUnit.DAYS);

        // Update last login time
        user.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(user);

        // Build current user VO
        CurrentUserVO currentUser = buildCurrentUser(user, roleIds);

        // Cache permissions in Redis for the JWT filter to load
        cachePermissions(user.getId(), currentUser.getPermissions());

        return LoginVO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(30 * 60L)
                .user(currentUser)
                .build();
    }

    /**
     * Get current user info
     */
    public CurrentUserVO getCurrentUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        List<SysUserRole> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId)
        );
        List<Long> roleIds = userRoles.stream().map(SysUserRole::getRoleId).toList();

        return buildCurrentUser(user, roleIds);
    }

    /**
     * Logout - remove token from Redis
     */
    public void logout(String token) {
        if (token != null) {
            redisUtil.removeToken(token);
        }
    }

    /**
     * Refresh access token using refresh token (does NOT require valid access token)
     */
    public LoginVO refreshByRefreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BizException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        // Parse and validate the refresh token
        io.jsonwebtoken.Claims claims;
        try {
            claims = jwtUtil.parseToken(refreshToken);
        } catch (io.jsonwebtoken.JwtException e) {
            throw new BizException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        // Verify it is indeed a refresh token
        String type = claims.get("type", String.class);
        if (!"refresh".equals(type)) {
            throw new BizException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        Long userId;
        try {
            userId = Long.parseLong(claims.getSubject());
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        // Check that the refresh token matches the one stored in Redis
        String storedRefresh = redisUtil.get(RedisUtil.REFRESH_PREFIX + userId);
        if (storedRefresh == null || !storedRefresh.equals(refreshToken)) {
            throw new BizException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new BizException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        List<SysUserRole> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId)
        );
        List<Long> roleIds = userRoles.stream().map(SysUserRole::getRoleId).toList();
        String roleCodes = "";
        if (CollUtil.isNotEmpty(roleIds)) {
            List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
            roleCodes = roles.stream().map(SysRole::getRoleCode).collect(Collectors.joining(","));
        }

        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getOrgId(), roleCodes);
        String newRefreshToken = jwtUtil.generateRefreshToken(user.getId());

        redisUtil.storeToken(accessToken, String.valueOf(user.getId()), 30);
        redisUtil.set(RedisUtil.REFRESH_PREFIX + user.getId(), newRefreshToken, 7, TimeUnit.DAYS);

        CurrentUserVO currentUser = buildCurrentUser(user, roleIds);

        // Cache permissions in Redis
        cachePermissions(user.getId(), currentUser.getPermissions());

        return LoginVO.builder()
                .accessToken(accessToken)
                .refreshToken(newRefreshToken)
                .expiresIn(30 * 60L)
                .user(currentUser)
                .build();
    }

    /**
     * Cache user permissions in Redis for the JWT filter
     */
    private void cachePermissions(Long userId, List<String> permissions) {
        if (CollUtil.isNotEmpty(permissions)) {
            redisUtil.set(RedisUtil.PERM_PREFIX + userId,
                    String.join(",", permissions), 30, TimeUnit.MINUTES);
        }
    }

    private CurrentUserVO buildCurrentUser(SysUser user, List<Long> roleIds) {
        // Get permissions from roles
        List<String> permissions = List.of();
        if (CollUtil.isNotEmpty(roleIds)) {
            List<SysRoleMenu> roleMenus = roleMenuMapper.selectList(
                    new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds)
            );
            List<Long> menuIds = roleMenus.stream().map(SysRoleMenu::getMenuId).toList();
            if (CollUtil.isNotEmpty(menuIds)) {
                List<SysMenu> menus = menuMapper.selectBatchIds(menuIds);
                permissions = menus.stream()
                        .map(SysMenu::getPermission)
                        .filter(p -> p != null && !p.isEmpty())
                        .distinct()
                        .toList();
            }
        }

        List<String> roleCodeList = List.of();
        if (CollUtil.isNotEmpty(roleIds)) {
            roleCodeList = roleMapper.selectBatchIds(roleIds).stream()
                    .map(SysRole::getRoleCode).toList();
        }

        return CurrentUserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .phone(user.getPhone())
                .email(user.getEmail())
                .avatar(user.getAvatar())
                .orgId(user.getOrgId())
                .roleCodes(roleCodeList)
                .permissions(permissions)
                .build();
    }
}
