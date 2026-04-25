package com.projectmanage.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectmanage.common.BusinessException;
import com.projectmanage.common.PageResult;
import com.projectmanage.common.Result;
import com.projectmanage.controller.dto.ExecutionGenerateRequest;
import com.projectmanage.controller.dto.ExecutionSubmitRequest;
import com.projectmanage.entity.ProjectMember;
import com.projectmanage.entity.TestExecution;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.ExecutionPushService;
import com.projectmanage.service.ProjectMemberService;
import com.projectmanage.service.TestExecutionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/executions")
@RequiredArgsConstructor
public class ExecutionController {

    private final TestExecutionService testExecutionService;
    private final ExecutionPushService executionPushService;
    private final ProjectMemberService projectMemberService;

    @GetMapping
    public Result<PageResult<TestExecution>> list(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long planId,
            @RequestParam(required = false) Integer result,
            @AuthenticationPrincipal LoginUser loginUser) {

        boolean isAdmin = loginUser.getRoles().contains("ADMIN");
        List<Long> allowedIds = null;
        if (!isAdmin) {
            allowedIds = projectMemberService.lambdaQuery()
                    .eq(ProjectMember::getUserId, loginUser.getSysUser().getId())
                    .list()
                    .stream().map(ProjectMember::getProjectId).toList();
            if (allowedIds.isEmpty()) {
                return Result.success(new PageResult<>(0L, List.of(), current, size));
            }
        }
        final List<Long> finalAllowedIds = allowedIds;

        LambdaQueryWrapper<TestExecution> wrapper = new LambdaQueryWrapper<TestExecution>()
                .in(!isAdmin, TestExecution::getProjectId, finalAllowedIds)
                .eq(projectId != null, TestExecution::getProjectId, projectId)
                .eq(planId != null, TestExecution::getPlanId, planId)
                .eq(result != null, TestExecution::getResult, result)
                .orderByDesc(TestExecution::getExecutedAt);
        Page<TestExecution> page = testExecutionService.page(new Page<>(current, size), wrapper);
        return Result.success(new PageResult<>(page.getTotal(), page.getRecords(), page.getCurrent(), page.getSize()));
    }

    @GetMapping("/{id}")
    public Result<TestExecution> detail(@PathVariable Long id) {
        TestExecution execution = testExecutionService.getById(id);
        if (execution == null) {
            throw new BusinessException("执行记录不存在");
        }
        return Result.success(execution);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    public Result<TestExecution> create(@RequestBody TestExecution execution,
                                        @AuthenticationPrincipal LoginUser loginUser) {
        if (execution.getCaseId() == null) {
            throw new BusinessException("caseId不能为空");
        }
        if (execution.getProjectId() == null) {
            throw new BusinessException("projectId不能为空");
        }
        if (execution.getResult() == null) {
            execution.setResult(0);
        }
        if (execution.getExecutedBy() == null) {
            execution.setExecutedBy(loginUser.getSysUser().getId());
        }
        if (execution.getExecutedAt() == null) {
            execution.setExecutedAt(LocalDateTime.now());
        }
        testExecutionService.save(execution);
        return Result.success(execution);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER','DEVELOPER')")
    public Result<TestExecution> update(@PathVariable Long id,
                                        @RequestBody TestExecution body,
                                        @AuthenticationPrincipal LoginUser loginUser) {
        TestExecution exist = testExecutionService.getById(id);
        if (exist == null) {
            throw new BusinessException("执行记录不存在");
        }

        body.setId(id);
        if (body.getExecutedBy() == null) {
            body.setExecutedBy(loginUser.getSysUser().getId());
        }
        if (body.getExecutedAt() == null) {
            body.setExecutedAt(LocalDateTime.now());
        }
        testExecutionService.updateById(body);
        return Result.success(testExecutionService.getById(id));
    }

    @GetMapping("/plans/{planId}/workbench")
    public Result<Map<String, Object>> workbench(@PathVariable Long planId) {
        return Result.success(testExecutionService.buildPlanWorkbench(planId));
    }

    @PostMapping("/plans/{planId}/generate")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    public Result<Map<String, Object>> generate(@PathVariable Long planId,
                                                @RequestBody(required = false) ExecutionGenerateRequest request,
                                                @AuthenticationPrincipal LoginUser loginUser) {
        boolean force = request != null && Boolean.TRUE.equals(request.getForce());
        int count = testExecutionService.generateExecutionsForPlan(planId, loginUser.getSysUser().getId(), force);
        return Result.success(Map.of("generated", count, "force", force));
    }

    @PostMapping("/plans/{planId}/submit")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER','DEVELOPER')")
    public Result<TestExecution> submit(@PathVariable Long planId,
                                        @Valid @RequestBody ExecutionSubmitRequest request,
                                        @AuthenticationPrincipal LoginUser loginUser) {
        TestExecution execution = testExecutionService.submitExecution(
                planId,
                request.getCaseId(),
                request.getResult(),
                request.getActualResult(),
                request.getRemark(),
                request.getDuration(),
                loginUser.getSysUser().getId()
        );
        return Result.success("执行结果提交成功", execution);
    }

    @PostMapping("/{id}/progress")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER','DEVELOPER')")
    public Result<Void> pushProgress(@PathVariable Long id,
                                     @RequestBody Map<String, Object> body) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("executionId", id);
        payload.put("progress", body.getOrDefault("progress", 0));
        payload.put("status", body.getOrDefault("status", "RUNNING"));
        payload.put("message", body.getOrDefault("message", ""));
        payload.put("timestamp", System.currentTimeMillis());
        executionPushService.push(id, payload);
        return Result.success();
    }
}
