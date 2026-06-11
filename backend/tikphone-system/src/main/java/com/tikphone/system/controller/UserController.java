package com.tikphone.system.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.system.dto.UserCreateDTO;
import com.tikphone.system.dto.UserUpdateDTO;
import com.tikphone.system.entity.SysUser;
import com.tikphone.system.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "User Management", description = "CRUD for system users/employees")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController extends BaseController {

    private final UserService userService;

    @Operation(summary = "List users (paginated)")
    @GetMapping
    @PreAuthorize("hasAuthority('system:user:view')")
    public R<PageResult<SysUser>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long orgId) {
        return userService.listUsers(page, size, keyword, status, orgId);
    }

    @Operation(summary = "Create user")
    @PostMapping
    @PreAuthorize("hasAuthority('system:user:view')")
    public R<SysUser> create(@Valid @RequestBody UserCreateDTO dto) {
        return userService.createUser(dto);
    }

    @Operation(summary = "Update user")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:view')")
    public R<SysUser> update(@PathVariable Long id, @RequestBody UserUpdateDTO dto) {
        return userService.updateUser(id, dto);
    }

    @Operation(summary = "Delete user (logical)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:view')")
    public R<Void> delete(@PathVariable Long id) {
        SysUser user = userService.getById(id);
        if (user != null) {
            user.setIsDeleted(1);
            userService.updateById(user);
        }
        return R.ok();
    }

    @Operation(summary = "Reset user password")
    @PutMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('BOSS')")
    public R<Void> resetPassword(@PathVariable Long id, @RequestParam String newPassword) {
        return userService.resetPassword(id, newPassword);
    }

    @Operation(summary = "Employee resignation transfer")
    @PutMapping("/{id}/resign-transfer")
    @PreAuthorize("hasRole('BOSS')")
    public R<Void> resignTransfer(@PathVariable Long id, @RequestParam Long toUserId) {
        return userService.resignTransfer(id, toUserId);
    }
}
