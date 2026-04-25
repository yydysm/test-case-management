package com.projectmanage.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectmanage.common.BusinessException;
import com.projectmanage.common.PageResult;
import com.projectmanage.common.Result;
import com.projectmanage.entity.ProjectMember;
import com.projectmanage.entity.TestCase;
import com.projectmanage.entity.TestPlan;
import com.projectmanage.entity.TestPlanCase;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.ProjectMemberService;
import com.projectmanage.service.TestCaseService;
import com.projectmanage.service.TestPlanCaseService;
import com.projectmanage.service.TestPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 测试计划 Controller
 */
@RestController
@RequestMapping("/test-plans")
@RequiredArgsConstructor
public class TestPlanController {

    private final TestPlanService testPlanService;
    private final TestPlanCaseService testPlanCaseService;
    private final TestCaseService testCaseService;
    private final ProjectMemberService projectMemberService;

    /** 分页列表（非ADMIN只返回自己参与项目的计划） */
    @GetMapping
    public Result<PageResult<TestPlan>> list(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) String name,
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

        LambdaQueryWrapper<TestPlan> wrapper = new LambdaQueryWrapper<TestPlan>()
                .in(!isAdmin, TestPlan::getProjectId, finalAllowedIds)
                .eq(projectId != null, TestPlan::getProjectId, projectId)
                .like(StringUtils.hasText(name), TestPlan::getName, name)
                .orderByDesc(TestPlan::getCreatedAt);
        Page<TestPlan> page = testPlanService.page(new Page<>(current, size), wrapper);
        return Result.success(new PageResult<>(page.getTotal(), page.getRecords(), page.getCurrent(), page.getSize()));
    }

    /** 详情 */
    @GetMapping("/{id}")
    public Result<TestPlan> detail(@PathVariable Long id) {
        TestPlan plan = testPlanService.getById(id);
        if (plan == null) throw new BusinessException("测试计划不存在");
        return Result.success(plan);
    }

    /** 新建 */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    public Result<TestPlan> create(@RequestBody TestPlan plan,
                                   @AuthenticationPrincipal LoginUser loginUser) {
        plan.setCreatedBy(loginUser.getSysUser().getId());
        if (plan.getStatus() == null) plan.setStatus(1);
        testPlanService.save(plan);
        return Result.success(plan);
    }

    /** 更新 */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    public Result<TestPlan> update(@PathVariable Long id, @RequestBody TestPlan plan) {
        if (testPlanService.getById(id) == null) throw new BusinessException("测试计划不存在");
        plan.setId(id);
        testPlanService.updateById(plan);
        return Result.success(testPlanService.getById(id));
    }

    /** 删除 */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    public Result<Void> delete(@PathVariable Long id) {
        if (testPlanService.getById(id) == null) throw new BusinessException("测试计划不存在");
        testPlanService.removeById(id);
        testPlanCaseService.lambdaUpdate().eq(TestPlanCase::getPlanId, id).remove();
        return Result.success();
    }

    /** 更新状态 */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @RequestBody Map<String, Integer> body) {
        TestPlan plan = testPlanService.getById(id);
        if (plan == null) throw new BusinessException("测试计划不存在");
        plan.setStatus(body.get("status"));
        testPlanService.updateById(plan);
        return Result.success();
    }

    /** 查询计划关联用例 */
    @GetMapping("/{id}/cases")
    public Result<List<TestCase>> planCases(@PathVariable Long id) {
        if (testPlanService.getById(id) == null) throw new BusinessException("测试计划不存在");
        List<Long> caseIds = testPlanCaseService.lambdaQuery()
                .eq(TestPlanCase::getPlanId, id)
                .orderByAsc(TestPlanCase::getSortOrder)
                .list()
                .stream().map(TestPlanCase::getCaseId).toList();
        if (caseIds.isEmpty()) return Result.success(List.of());
        return Result.success(testCaseService.listByIds(caseIds));
    }

    /** 关联用例到计划 */
    @PostMapping("/{id}/cases")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    public Result<Void> addPlanCase(@PathVariable Long id,
                                    @RequestBody Map<String, Object> body) {
        if (testPlanService.getById(id) == null) throw new BusinessException("测试计划不存在");
        Long caseId = body.get("caseId") == null ? null : Long.valueOf(body.get("caseId").toString());
        Integer sortOrder = body.get("sortOrder") == null ? 0 : Integer.valueOf(body.get("sortOrder").toString());
        if (caseId == null || testCaseService.getById(caseId) == null) throw new BusinessException("用例不存在");

        boolean exists = testPlanCaseService.lambdaQuery()
                .eq(TestPlanCase::getPlanId, id)
                .eq(TestPlanCase::getCaseId, caseId)
                .exists();
        if (!exists) {
            TestPlanCase rel = new TestPlanCase();
            rel.setPlanId(id);
            rel.setCaseId(caseId);
            rel.setSortOrder(sortOrder);
            testPlanCaseService.save(rel);
        }
        return Result.success();
    }

    /** 从计划中移除用例 */
    @DeleteMapping("/{id}/cases/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    public Result<Void> removePlanCase(@PathVariable Long id, @PathVariable Long caseId) {
        testPlanCaseService.lambdaUpdate()
                .eq(TestPlanCase::getPlanId, id)
                .eq(TestPlanCase::getCaseId, caseId)
                .remove();
        return Result.success();
    }
}
