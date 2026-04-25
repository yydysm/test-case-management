package com.projectmanage.controller;

import com.projectmanage.common.BusinessException;
import com.projectmanage.common.Result;
import com.projectmanage.controller.dto.LoginRequest;
import com.projectmanage.controller.dto.LoginResponse;
import com.projectmanage.controller.dto.UserInfoVO;
import com.projectmanage.entity.SysUser;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.SysUserService;
import com.projectmanage.utils.JwtUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 认证控制器
 * 提供登录、退出、获取用户信息接口
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtils              jwtUtils;
    private final SysUserService        sysUserService;

    /**
     * 用户登录
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(), request.getPassword()));

            LoginUser loginUser = (LoginUser) authentication.getPrincipal();
            SysUser   sysUser   = loginUser.getSysUser();

            String token = jwtUtils.generateToken(sysUser.getId(), sysUser.getUsername());

            sysUserService.lambdaUpdate()
                    .eq(SysUser::getId, sysUser.getId())
                    .set(SysUser::getLastLoginAt, LocalDateTime.now())
                    .update();

            log.info("用户登录成功: {}", sysUser.getUsername());

            UserInfoVO userInfoVO = UserInfoVO.fromSysUser(sysUser);
            userInfoVO.setRoles(loginUser.getRoles());
            return Result.success(new LoginResponse(token, userInfoVO));

        } catch (BadCredentialsException e) {
            throw new BusinessException(Result.BAD_REQUEST, "用户名或密码错误");
        } catch (DisabledException e) {
            throw new BusinessException(Result.BAD_REQUEST, "账号已被禁用");
        }
    }

    /**
     * 退出登录
     * POST /api/auth/logout
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        SecurityContextHolder.clearContext();
        return Result.success("退出成功", null);
    }

    /**
     * 获取当前登录用户信息
     * GET /api/auth/info
     */
    @GetMapping("/info")
    public Result<UserInfoVO> getUserInfo() {
        LoginUser loginUser = (LoginUser) SecurityContextHolder
                .getContext().getAuthentication().getPrincipal();
        SysUser sysUser = sysUserService.getById(loginUser.getSysUser().getId());
        UserInfoVO vo = UserInfoVO.fromSysUser(sysUser);
        vo.setRoles(loginUser.getRoles());
        return Result.success(vo);
    }

    /**
     * 更新个人信息
     * PUT /api/auth/profile
     */
    @PutMapping("/profile")
    public Result<UserInfoVO> updateProfile(
            @RequestBody SysUser updateReq,
            @AuthenticationPrincipal LoginUser loginUser) {
        SysUser user = sysUserService.getById(loginUser.getSysUser().getId());
        if (user == null) throw new BusinessException("用户不存在");
        if (updateReq.getRealName() != null) user.setRealName(updateReq.getRealName());
        if (updateReq.getEmail()    != null) user.setEmail(updateReq.getEmail());
        if (updateReq.getPhone()    != null) user.setPhone(updateReq.getPhone());
        if (updateReq.getAvatar()   != null) user.setAvatar(updateReq.getAvatar());
        sysUserService.updateById(user);
        UserInfoVO vo = UserInfoVO.fromSysUser(user);
        vo.setRoles(loginUser.getRoles());
        return Result.success(vo);
    }

    /**
     * 修改密码
     * PUT /api/auth/password
     */
    @PutMapping("/password")
    public Result<Void> updatePassword(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal LoginUser loginUser) {
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        if (oldPassword == null || newPassword == null) throw new BusinessException("参数不能为空");
        if (newPassword.length() < 6) throw new BusinessException("新密码不能少于6位");

        SysUser user = sysUserService.getById(loginUser.getSysUser().getId());
        org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder encoder =
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        if (!encoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        user.setPassword(encoder.encode(newPassword));
        sysUserService.updateById(user);
        return Result.success("密码修改成功", null);
    }
}
