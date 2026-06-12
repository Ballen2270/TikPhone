package com.tikphone.system.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService 单元测试")
class AuthServiceTest {

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private SysUserRoleMapper userRoleMapper;

    @Mock
    private SysRoleMapper roleMapper;

    @Mock
    private SysRoleMenuMapper roleMenuMapper;

    @Mock
    private SysMenuMapper menuMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private RedisUtil redisUtil;

    @InjectMocks
    private AuthService authService;

    private SysUser testUser;
    private SysUserRole testUserRole;
    private SysRole testRole;
    private SysRoleMenu testRoleMenu;
    private SysMenu testMenu;
    private LoginDTO loginDTO;

    @BeforeEach
    void setUp() {
        testUser = new SysUser();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("$2a$10$encodedpassword");
        testUser.setRealName("Test User");
        testUser.setPhone("+2341234567890");
        testUser.setEmail("test@tikphone.com");
        testUser.setOrgId(1L);
        testUser.setStatus(1);
        testUser.setIsDeleted(0);

        testUserRole = new SysUserRole();
        testUserRole.setId(1L);
        testUserRole.setUserId(1L);
        testUserRole.setRoleId(10L);

        testRole = new SysRole();
        testRole.setId(10L);
        testRole.setRoleName("Sales");
        testRole.setRoleCode("SALES");

        testRoleMenu = new SysRoleMenu();
        testRoleMenu.setId(1L);
        testRoleMenu.setRoleId(10L);
        testRoleMenu.setMenuId(100L);

        testMenu = new SysMenu();
        testMenu.setId(100L);
        testMenu.setPermission("customer:list");

        loginDTO = new LoginDTO();
        loginDTO.setUsername("testuser");
        loginDTO.setPassword("password123");
    }

    @Nested
    @DisplayName("登录测试")
    class LoginTests {

        @Test
        @DisplayName("登录成功 - 返回token和用户信息")
        void login_success() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(passwordEncoder.matches("password123", "$2a$10$encodedpassword")).thenReturn(true);
            when(userRoleMapper.selectList(any())).thenReturn(List.of(testUserRole));
            when(roleMapper.selectBatchIds(List.of(10L))).thenReturn(List.of(testRole));
            when(jwtUtil.generateAccessToken(eq(1L), eq("testuser"), eq(1L), eq("SALES"))).thenReturn("access-token");
            when(jwtUtil.generateRefreshToken(1L)).thenReturn("refresh-token");
            when(roleMenuMapper.selectList(any())).thenReturn(List.of(testRoleMenu));
            when(menuMapper.selectBatchIds(List.of(100L))).thenReturn(List.of(testMenu));

            LoginVO result = authService.login(loginDTO);

            assertThat(result).isNotNull();
            assertThat(result.getAccessToken()).isEqualTo("access-token");
            assertThat(result.getRefreshToken()).isEqualTo("refresh-token");
            assertThat(result.getExpiresIn()).isEqualTo(30 * 60L);
            assertThat(result.getUser()).isNotNull();
            assertThat(result.getUser().getUsername()).isEqualTo("testuser");

            verify(redisUtil).storeToken("access-token", "1", 30);
            verify(redisUtil).set(eq(RedisUtil.REFRESH_PREFIX + "1"), eq("refresh-token"), eq(7L), any());
            verify(userMapper).updateById(testUser);
            assertThat(testUser.getLastLoginTime()).isNotNull();
        }

        @Test
        @DisplayName("登录失败 - 用户不存在")
        void login_userNotFound() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            assertThatThrownBy(() -> authService.login(loginDTO))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.AUTH_LOGIN_FAILED.getCode());
                    });

            verify(passwordEncoder, never()).matches(anyString(), anyString());
        }

        @Test
        @DisplayName("登录失败 - 密码错误")
        void login_wrongPassword() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(passwordEncoder.matches("password123", "$2a$10$encodedpassword")).thenReturn(false);

            assertThatThrownBy(() -> authService.login(loginDTO))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.AUTH_LOGIN_FAILED.getCode());
                    });

            verify(jwtUtil, never()).generateAccessToken(anyLong(), anyString(), any(), anyString());
        }

        @Test
        @DisplayName("登录失败 - 账号已禁用")
        void login_disabledAccount() {
            testUser.setStatus(0);
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(passwordEncoder.matches("password123", "$2a$10$encodedpassword")).thenReturn(true);

            assertThatThrownBy(() -> authService.login(loginDTO))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.AUTH_ACCOUNT_DISABLED.getCode());
                    });
        }

        @Test
        @DisplayName("登录成功 - 用户无角色时roleCodes为空字符串")
        void login_noRoles() {
            when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(testUser);
            when(passwordEncoder.matches("password123", "$2a$10$encodedpassword")).thenReturn(true);
            when(userRoleMapper.selectList(any())).thenReturn(Collections.emptyList());
            when(jwtUtil.generateAccessToken(eq(1L), eq("testuser"), eq(1L), eq(""))).thenReturn("access-token");
            when(jwtUtil.generateRefreshToken(1L)).thenReturn("refresh-token");

            LoginVO result = authService.login(loginDTO);

            assertThat(result).isNotNull();
            assertThat(result.getAccessToken()).isEqualTo("access-token");
            verify(jwtUtil).generateAccessToken(1L, "testuser", 1L, "");
        }
    }

    @Nested
    @DisplayName("获取当前用户测试")
    class GetCurrentUserTests {

        @Test
        @DisplayName("获取当前用户成功")
        void getCurrentUser_success() {
            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userRoleMapper.selectList(any())).thenReturn(List.of(testUserRole));
            when(roleMapper.selectBatchIds(List.of(10L))).thenReturn(List.of(testRole));
            when(roleMenuMapper.selectList(any())).thenReturn(List.of(testRoleMenu));
            when(menuMapper.selectBatchIds(List.of(100L))).thenReturn(List.of(testMenu));

            CurrentUserVO result = authService.getCurrentUser(1L);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getUsername()).isEqualTo("testuser");
            assertThat(result.getRealName()).isEqualTo("Test User");
            assertThat(result.getRoleCodes()).containsExactly("SALES");
            assertThat(result.getPermissions()).containsExactly("customer:list");
        }

        @Test
        @DisplayName("获取当前用户失败 - 用户不存在")
        void getCurrentUser_notFound() {
            when(userMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> authService.getCurrentUser(999L))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.UNAUTHORIZED.getCode());
                    });
        }
    }

    @Nested
    @DisplayName("登出测试")
    class LogoutTests {

        @Test
        @DisplayName("登出成功 - token非空时移除Redis中的token")
        void logout_withToken() {
            authService.logout("some-token");

            verify(redisUtil).removeToken("some-token");
        }

        @Test
        @DisplayName("登出 - token为空时不操作Redis")
        void logout_nullToken() {
            authService.logout(null);

            verify(redisUtil, never()).removeToken(anyString());
        }
    }

    @Nested
    @DisplayName("刷新Token测试")
    class RefreshTests {

        @Test
        @DisplayName("刷新Token成功")
        void refresh_success() {
            // Mock JWT parse to return valid refresh token claims
            io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
            when(mockClaims.get("type", String.class)).thenReturn("refresh");
            when(mockClaims.getSubject()).thenReturn("1");
            when(jwtUtil.parseToken("old-refresh-token")).thenReturn(mockClaims);

            // Mock Redis stored refresh token
            when(redisUtil.get(RedisUtil.REFRESH_PREFIX + "1")).thenReturn("old-refresh-token");

            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userRoleMapper.selectList(any())).thenReturn(List.of(testUserRole));
            when(roleMapper.selectBatchIds(List.of(10L))).thenReturn(List.of(testRole));
            when(jwtUtil.generateAccessToken(eq(1L), eq("testuser"), eq(1L), eq("SALES"))).thenReturn("new-access");
            when(jwtUtil.generateRefreshToken(1L)).thenReturn("new-refresh");
            when(roleMenuMapper.selectList(any())).thenReturn(List.of(testRoleMenu));
            when(menuMapper.selectBatchIds(List.of(100L))).thenReturn(List.of(testMenu));

            LoginVO result = authService.refreshByRefreshToken("old-refresh-token");

            assertThat(result).isNotNull();
            assertThat(result.getAccessToken()).isEqualTo("new-access");
            assertThat(result.getRefreshToken()).isEqualTo("new-refresh");
            assertThat(result.getUser()).isNotNull();

            verify(redisUtil).storeToken("new-access", "1", 30);
            verify(redisUtil).set(eq(RedisUtil.REFRESH_PREFIX + "1"), eq("new-refresh"), eq(7L), any());
        }

        @Test
        @DisplayName("刷新Token失败 - 用户不存在")
        void refresh_userNotFound() {
            io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
            when(mockClaims.get("type", String.class)).thenReturn("refresh");
            when(mockClaims.getSubject()).thenReturn("999");
            when(jwtUtil.parseToken("old-refresh-token")).thenReturn(mockClaims);
            when(redisUtil.get(RedisUtil.REFRESH_PREFIX + "999")).thenReturn("old-refresh-token");

            when(userMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> authService.refreshByRefreshToken("old-refresh-token"))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.AUTH_TOKEN_INVALID.getCode());
                    });
        }

        @Test
        @DisplayName("刷新Token失败 - 无效的refresh token")
        void refresh_invalidToken() {
            when(jwtUtil.parseToken("bad-token")).thenThrow(new io.jsonwebtoken.JwtException("Invalid"));

            assertThatThrownBy(() -> authService.refreshByRefreshToken("bad-token"))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.AUTH_TOKEN_INVALID.getCode());
                    });
        }

        @Test
        @DisplayName("刷新Token失败 - token类型不正确")
        void refresh_wrongTokenType() {
            io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
            when(mockClaims.get("type", String.class)).thenReturn("access");
            when(jwtUtil.parseToken("access-token-used-as-refresh")).thenReturn(mockClaims);

            assertThatThrownBy(() -> authService.refreshByRefreshToken("access-token-used-as-refresh"))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.AUTH_TOKEN_INVALID.getCode());
                    });
        }

        @Test
        @DisplayName("刷新Token失败 - Redis中无存储的refresh token")
        void refresh_storedRefreshNotFound() {
            io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
            when(mockClaims.get("type", String.class)).thenReturn("refresh");
            when(mockClaims.getSubject()).thenReturn("1");
            when(jwtUtil.parseToken("old-refresh-token")).thenReturn(mockClaims);
            when(redisUtil.get(RedisUtil.REFRESH_PREFIX + "1")).thenReturn(null);

            assertThatThrownBy(() -> authService.refreshByRefreshToken("old-refresh-token"))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.AUTH_TOKEN_INVALID.getCode());
                    });
        }

        @Test
        @DisplayName("刷新Token失败 - refresh token与Redis不匹配")
        void refresh_tokenMismatch() {
            io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
            when(mockClaims.get("type", String.class)).thenReturn("refresh");
            when(mockClaims.getSubject()).thenReturn("1");
            when(jwtUtil.parseToken("tampered-token")).thenReturn(mockClaims);
            when(redisUtil.get(RedisUtil.REFRESH_PREFIX + "1")).thenReturn("different-stored-token");

            assertThatThrownBy(() -> authService.refreshByRefreshToken("tampered-token"))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.AUTH_TOKEN_INVALID.getCode());
                    });
        }
    }
}
