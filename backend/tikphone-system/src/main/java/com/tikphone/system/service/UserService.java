package com.tikphone.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.system.dto.UserCreateDTO;
import com.tikphone.system.dto.UserUpdateDTO;
import com.tikphone.system.entity.SysUser;
import com.tikphone.system.entity.SysUserRole;
import com.tikphone.system.mapper.SysUserMapper;
import com.tikphone.system.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * User management service
 */
@Service
@RequiredArgsConstructor
public class UserService extends ServiceImpl<SysUserMapper, SysUser> {

    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final RedisUtil redisUtil;

    /**
     * Paginated user list
     */
    public R<PageResult<SysUser>> listUsers(int page, int size, String keyword, Integer status, Long orgId) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getIsDeleted, 0)
                .like(keyword != null, SysUser::getRealName, keyword)
                .or().like(keyword != null, SysUser::getUsername, keyword)
                .eq(status != null, SysUser::getStatus, status)
                .eq(orgId != null, SysUser::getOrgId, orgId)
                .orderByDesc(SysUser::getCreateTime);

        Page<SysUser> result = this.page(new Page<>(page, size), wrapper);
        // Clear passwords in response
        result.getRecords().forEach(u -> u.setPassword(null));
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    /**
     * Create user
     */
    @Transactional
    public R<SysUser> createUser(UserCreateDTO dto) {
        // Check username uniqueness
        long count = this.count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername())
                .eq(SysUser::getIsDeleted, 0));
        if (count > 0) {
            throw new BizException(400, "Username already exists");
        }

        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setAvatar(dto.getAvatar());
        user.setOrgId(dto.getOrgId());
        user.setStatus(1);
        this.save(user);

        // Assign roles
        if (CollUtil.isNotEmpty(dto.getRoleIds())) {
            for (Long roleId : dto.getRoleIds()) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(user.getId());
                userRole.setRoleId(roleId);
                userRoleMapper.insert(userRole);
            }
        }

        user.setPassword(null);
        return R.ok(user);
    }

    /**
     * Update user
     */
    @Transactional
    public R<SysUser> updateUser(Long id, UserUpdateDTO dto) {
        SysUser user = this.getById(id);
        if (user == null) {
            throw new BizException(400, "User not found");
        }

        if (dto.getRealName() != null) user.setRealName(dto.getRealName());
        if (dto.getPhone() != null) user.setPhone(dto.getPhone());
        if (dto.getEmail() != null) user.setEmail(dto.getEmail());
        if (dto.getAvatar() != null) user.setAvatar(dto.getAvatar());
        if (dto.getOrgId() != null) user.setOrgId(dto.getOrgId());
        if (dto.getStatus() != null) user.setStatus(dto.getStatus());
        this.updateById(user);

        // Update roles
        if (dto.getRoleIds() != null) {
            userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                    .eq(SysUserRole::getUserId, id));
            for (Long roleId : dto.getRoleIds()) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(id);
                userRole.setRoleId(roleId);
                userRoleMapper.insert(userRole);
            }
            // Clear permission cache
            redisUtil.delete(RedisUtil.PERM_PREFIX + id);
        }

        user.setPassword(null);
        return R.ok(user);
    }

    /**
     * Reset password
     */
    public R<Void> resetPassword(Long id, String newPassword) {
        SysUser user = this.getById(id);
        if (user == null) {
            throw new BizException(400, "User not found");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        this.updateById(user);
        return R.ok();
    }

    /**
     * Employee resignation transfer - reassign all customers
     */
    @Transactional
    public R<Void> resignTransfer(Long fromUserId, Long toUserId) {
        // Mark user as resigned
        SysUser user = this.getById(fromUserId);
        if (user == null) throw new BizException(400, "User not found");
        user.setStatus(2); // Resigned
        this.updateById(user);
        // Customer reassignment is handled in CRM module's CustomerService
        return R.ok();
    }
}
