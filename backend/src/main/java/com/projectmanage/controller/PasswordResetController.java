package com.projectmanage.controller;

import com.projectmanage.common.Result;
import com.projectmanage.entity.PasswordResetRequest;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.PasswordResetRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 密码重置申请 Controller
 */
@RestController
@RequestMapping("/password-reset")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetRequestService passwordResetRequestService;

    /**
     * 提交忘记密码申请（无需登录）
     * POST /api/password-reset/request
     */
    @PostMapping("/request")
    public Result<Void> submitRequest(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        if (username == null || username.isBlank()) {
            return Result.fail("用户名不能为空");
        }
        passwordResetRequestService.submitRequest(username.trim());
        return Result.success("申请已提交，请联系管理员处理", null);
    }

    /**
     * 查询待处理申请列表（仅ADMIN）
     * GET /api/password-reset/pending
     */
    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<PasswordResetRequest>> listPending() {
        return Result.success(passwordResetRequestService.listPending());
    }

    /**
     * 查询待处理申请数量（仅ADMIN，用于右上角角标）
     * GET /api/password-reset/pending/count
     */
    @GetMapping("/pending/count")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Long> pendingCount() {
        long count = passwordResetRequestService.lambdaQuery()
                .eq(PasswordResetRequest::getStatus, 0)
                .count();
        return Result.success(count);
    }

    /**
     * 管理员处理申请：将密码重置为真实姓名小写拼音
     * POST /api/password-reset/{id}/handle
     */
    @PostMapping("/{id}/handle")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<String> handleRequest(@PathVariable Long id,
                                        @AuthenticationPrincipal LoginUser loginUser) {
        String newPassword = passwordResetRequestService.handleRequest(id, loginUser.getSysUser().getId());
        return Result.success("密码已重置为：" + newPassword, newPassword);
    }
}
