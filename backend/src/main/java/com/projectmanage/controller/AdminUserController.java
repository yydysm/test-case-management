package com.projectmanage.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectmanage.common.BusinessException;
import com.projectmanage.common.PageResult;
import com.projectmanage.common.Result;
import com.projectmanage.entity.SysRole;
import com.projectmanage.entity.SysUser;
import com.projectmanage.entity.SysUserRole;
import com.projectmanage.mapper.PasswordResetRequestMapper;
import com.projectmanage.mapper.ProjectMemberMapper;
import com.projectmanage.mapper.SysRoleMapper;
import com.projectmanage.mapper.SysUserMapper;
import com.projectmanage.mapper.SysUserRoleMapper;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.SysUserService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final SysUserService sysUserService;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final PasswordResetRequestMapper passwordResetRequestMapper;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size,
            @RequestParam(required = false) String keyword) {

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .and(StringUtils.hasText(keyword), q -> q
                        .like(SysUser::getUsername, keyword)
                        .or()
                        .like(SysUser::getRealName, keyword)
                        .or()
                        .like(SysUser::getEmail, keyword))
                .orderByDesc(SysUser::getCreatedAt);

        Page<SysUser> page = sysUserService.page(new Page<>(current, size), wrapper);
        List<Map<String, Object>> records = page.getRecords().stream().map(user -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("username", user.getUsername());
            row.put("realName", user.getRealName());
            row.put("email", user.getEmail());
            row.put("phone", user.getPhone());
            row.put("status", user.getStatus());
            row.put("lastLoginAt", user.getLastLoginAt());
            row.put("createdAt", user.getCreatedAt());
            row.put("roles", sysUserRoleMapper.selectRoleCodesByUserId(user.getId()));
            return row;
        }).toList();

        return Result.success(new PageResult<>(page.getTotal(), records, page.getCurrent(), page.getSize()));
    }

    @GetMapping("/roles")
    public Result<List<Map<String, Object>>> roles() {
        List<Map<String, Object>> roles = sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getStatus, 1)
                        .eq(SysRole::getDeleted, 0)
                        .orderByAsc(SysRole::getId))
                .stream()
                .map(role -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", role.getId());
                    row.put("roleName", role.getRoleName());
                    row.put("roleCode", role.getRoleCode());
                    row.put("description", role.getDescription());
                    return row;
                })
                .toList();
        return Result.success(roles);
    }

    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> create(@RequestBody UserCreateRequest request) {
        validateCreateRequest(request);

        if (sysUserService.getByUsername(request.getUsername().trim()) != null) {
            throw new BusinessException(Result.BAD_REQUEST, "用户名已存在");
        }

        SysRole role = getRoleByCode(request.getRoleCode());

        SysUser user = new SysUser();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(valueOrEmpty(request.getRealName()));
        user.setEmail(valueOrEmpty(request.getEmail()));
        user.setPhone(valueOrEmpty(request.getPhone()));
        user.setAvatar(valueOrEmpty(request.getAvatar()));
        user.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        sysUserService.save(user);

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        sysUserRoleMapper.insert(userRole);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("roleCode", role.getRoleCode());
        return Result.success("用户创建成功", data);
    }

    @DeleteMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(@PathVariable Long id,
                               @AuthenticationPrincipal LoginUser loginUser) {
        if (loginUser.getSysUser().getId().equals(id)) {
            throw new BusinessException(Result.BAD_REQUEST, "不能删除当前登录账号");
        }

        SysUser user = sysUserService.getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        sysUserRoleMapper.deleteByUserId(id);
        projectMemberMapper.deleteByUserId(id);
        passwordResetRequestMapper.deleteByUsername(user.getUsername());
        sysUserMapper.physicalDeleteById(id);
        return Result.success();
    }

    private void validateCreateRequest(UserCreateRequest request) {
        if (request == null) {
            throw new BusinessException(Result.BAD_REQUEST, "请求参数不能为空");
        }
        if (!StringUtils.hasText(request.getUsername())) {
            throw new BusinessException(Result.BAD_REQUEST, "用户名不能为空");
        }
        if (!StringUtils.hasText(request.getPassword())) {
            throw new BusinessException(Result.BAD_REQUEST, "密码不能为空");
        }
        if (request.getPassword().length() < 6) {
            throw new BusinessException(Result.BAD_REQUEST, "密码不能少于6位");
        }
        if (!StringUtils.hasText(request.getRoleCode())) {
            throw new BusinessException(Result.BAD_REQUEST, "角色不能为空");
        }
        if (!StringUtils.hasText(request.getEmail())) {
            throw new BusinessException(Result.BAD_REQUEST, "邮箱不能为空");
        }
        boolean emailExists = sysUserService.lambdaQuery()
                .eq(SysUser::getEmail, request.getEmail().trim())
                .exists();
        if (emailExists) {
            throw new BusinessException(Result.BAD_REQUEST, "邮箱已存在");
        }
        if (request.getStatus() != null && request.getStatus() != 0 && request.getStatus() != 1) {
            throw new BusinessException(Result.BAD_REQUEST, "账号状态非法");
        }
    }

    private SysRole getRoleByCode(String roleCode) {
        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode.trim().toUpperCase())
                .eq(SysRole::getStatus, 1)
                .eq(SysRole::getDeleted, 0));
        if (role == null) {
            throw new BusinessException(Result.BAD_REQUEST, "角色不存在或已禁用");
        }
        return role;
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    @Data
    public static class UserCreateRequest {
        private String username;
        private String password;
        private String realName;
        private String email;
        private String phone;
        private String avatar;
        private Integer status;
        private String roleCode;
    }
}
