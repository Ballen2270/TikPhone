package com.tikphone.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.system.dto.UserCreateDTO;
import com.tikphone.system.dto.UserUpdateDTO;
import com.tikphone.system.entity.SysUser;
import com.tikphone.system.entity.SysUserRole;
import com.tikphone.system.mapper.SysUserMapper;
import com.tikphone.system.mapper.SysUserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService 单元测试")
class UserServiceTest {

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private SysUserRoleMapper userRoleMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RedisUtil redisUtil;

    @InjectMocks
    private UserService userService;

    private SysUser testUser;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userService, "baseMapper", userMapper);

        testUser = new SysUser();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("$2a$10$encoded");
        testUser.setRealName("Test User");
        testUser.setPhone("+2341234567890");
        testUser.setEmail("test@tikphone.com");
        testUser.setOrgId(1L);
        testUser.setStatus(1);
        testUser.setIsDeleted(0);
    }

    @Nested
    @DisplayName("创建用户测试")
    class CreateUserTests {

        @Test
        @DisplayName("创建用户成功 - 用户名唯一，保存并分配角色")
        void createUser_success() {
            UserCreateDTO dto = new UserCreateDTO();
            dto.setUsername("newuser");
            dto.setPassword("password123");
            dto.setRealName("New User");
            dto.setPhone("+2340000000000");
            dto.setOrgId(1L);
            dto.setRoleIds(List.of(10L, 20L));

            when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$newencoded");
            when(userMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
                SysUser user = invocation.getArgument(0);
                user.setId(100L);
                return 1;
            });

            var result = userService.createUser(dto);

            assertThat(result).isNotNull();
            assertThat(result.getData()).isNotNull();
            assertThat(result.getData().getPassword()).isNull(); // password cleared

            verify(userMapper).insert(any(SysUser.class));
            verify(passwordEncoder).encode("password123");

            // Two role inserts
            verify(userRoleMapper, times(2)).insert(any(SysUserRole.class));
        }

        @Test
        @DisplayName("创建用户失败 - 用户名已存在")
        void createUser_duplicateUsername() {
            UserCreateDTO dto = new UserCreateDTO();
            dto.setUsername("existinguser");
            dto.setPassword("password123");
            dto.setRealName("Existing");

            when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

            assertThatThrownBy(() -> userService.createUser(dto))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("Username already exists");

            verify(userMapper, never()).insert(any(SysUser.class));
        }

        @Test
        @DisplayName("创建用户成功 - 无角色时不插入角色记录")
        void createUser_noRoles() {
            UserCreateDTO dto = new UserCreateDTO();
            dto.setUsername("noroleuser");
            dto.setPassword("password123");
            dto.setRealName("No Role User");
            dto.setRoleIds(Collections.emptyList());

            when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(passwordEncoder.encode("password123")).thenReturn("$2a$10$encoded");
            when(userMapper.insert(any(SysUser.class))).thenReturn(1);

            userService.createUser(dto);

            verify(userRoleMapper, never()).insert(any(SysUserRole.class));
        }
    }

    @Nested
    @DisplayName("更新用户测试")
    class UpdateUserTests {

        @Test
        @DisplayName("更新用户成功 - 字段更新、角色替换、缓存清除")
        void updateUser_success() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setRealName("Updated Name");
            dto.setEmail("updated@test.com");
            dto.setRoleIds(List.of(30L));

            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

            var result = userService.updateUser(1L, dto);

            assertThat(result).isNotNull();
            assertThat(result.getData().getRealName()).isEqualTo("Updated Name");
            assertThat(result.getData().getPassword()).isNull();

            verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
            verify(userRoleMapper).insert(any(SysUserRole.class));
            verify(redisUtil).delete(RedisUtil.PERM_PREFIX + "1");
        }

        @Test
        @DisplayName("更新用户失败 - 用户不存在")
        void updateUser_notFound() {
            when(userMapper.selectById(999L)).thenReturn(null);

            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setRealName("Updated");

            assertThatThrownBy(() -> userService.updateUser(999L, dto))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("User not found");
        }

        @Test
        @DisplayName("更新用户成功 - roleIds为null时不修改角色")
        void updateUser_noRoleChange() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setRealName("Updated Name");
            // roleIds is null by default

            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

            userService.updateUser(1L, dto);

            verify(userRoleMapper, never()).delete(any());
            verify(userRoleMapper, never()).insert(any(SysUserRole.class));
            verify(redisUtil, never()).delete(anyString());
        }
    }

    @Nested
    @DisplayName("重置密码测试")
    class ResetPasswordTests {

        @Test
        @DisplayName("重置密码成功 - 编码并更新")
        void resetPassword_success() {
            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(passwordEncoder.encode("newpassword")).thenReturn("$2a$10$newpass");
            when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

            userService.resetPassword(1L, "newpassword");

            ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
            verify(userMapper).updateById(captor.capture());
            assertThat(captor.getValue().getPassword()).isEqualTo("$2a$10$newpass");
        }

        @Test
        @DisplayName("重置密码失败 - 用户不存在")
        void resetPassword_notFound() {
            when(userMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> userService.resetPassword(999L, "newpassword"))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("User not found");
        }
    }

    @Nested
    @DisplayName("离职交接测试")
    class ResignTransferTests {

        @Test
        @DisplayName("离职交接成功 - 状态设为2(已离职)")
        void resignTransfer_success() {
            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

            userService.resignTransfer(1L, 2L);

            ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
            verify(userMapper).updateById(captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo(2);
        }
    }
}
