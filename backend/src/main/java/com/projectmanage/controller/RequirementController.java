package com.projectmanage.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectmanage.common.BusinessException;
import com.projectmanage.common.PageResult;
import com.projectmanage.common.Result;
import com.projectmanage.controller.dto.RequirementBindCasesRequest;
import com.projectmanage.entity.ProjectMember;
import com.projectmanage.entity.Requirement;
import com.projectmanage.entity.TestCase;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.ProjectMemberService;
import com.projectmanage.service.RequirementService;
import com.projectmanage.service.RequirementTestCaseService;
import com.projectmanage.service.TestCaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/requirements")
@RequiredArgsConstructor
public class RequirementController {

    private final RequirementService requirementService;
    private final RequirementTestCaseService requirementTestCaseService;
    private final TestCaseService testCaseService;
    private final ProjectMemberService projectMemberService;

    @GetMapping
    public Result<PageResult<Requirement>> list(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) String title,
            @AuthenticationPrincipal LoginUser loginUser) {

        boolean isAdmin = loginUser.getRoles().contains("ADMIN");
        List<Long> allowedProjectIds;

        if (isAdmin) {
            allowedProjectIds = projectId == null ? null : List.of(projectId);
        } else {
            List<Long> memberProjectIds = projectMemberService.lambdaQuery()
                    .eq(ProjectMember::getUserId, loginUser.getSysUser().getId())
                    .list()
                    .stream()
                    .map(ProjectMember::getProjectId)
                    .distinct()
                    .toList();

            if (memberProjectIds.isEmpty()) {
                return Result.success(new PageResult<>(0L, List.of(), current, size));
            }
            if (projectId != null && !memberProjectIds.contains(projectId)) {
                return Result.success(new PageResult<>(0L, List.of(), current, size));
            }
            allowedProjectIds = projectId == null ? memberProjectIds : List.of(projectId);
        }

        Page<Requirement> page = requirementService.pageList(current, size, allowedProjectIds, title);
        return Result.success(new PageResult<>(page.getTotal(), page.getRecords(), page.getCurrent(), page.getSize()));
    }

    @GetMapping("/{id}")
    public Result<Requirement> detail(@PathVariable Long id,
                                      @AuthenticationPrincipal LoginUser loginUser) {
        Requirement requirement = requirementService.getById(id);
        if (requirement == null) {
            throw new BusinessException("需求不存在");
        }
        ensureProjectReadable(requirement.getProjectId(), loginUser);
        return Result.success(requirement);
    }

    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @PostMapping
    public Result<Requirement> create(@RequestBody Requirement requirement,
                                      @AuthenticationPrincipal LoginUser loginUser) {
        ensureProjectReadable(requirement.getProjectId(), loginUser);
        return Result.success("需求创建成功", requirementService.saveRequirement(requirement, loginUser.getSysUser().getId()));
    }

    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @PutMapping("/{id}")
    public Result<Requirement> update(@PathVariable Long id,
                                      @RequestBody Requirement requirement,
                                      @AuthenticationPrincipal LoginUser loginUser) {
        Requirement exist = requirementService.getById(id);
        if (exist == null) {
            throw new BusinessException("需求不存在");
        }
        ensureProjectReadable(exist.getProjectId(), loginUser);
        requirement.setId(id);
        return Result.success("需求更新成功", requirementService.saveRequirement(requirement, loginUser.getSysUser().getId()));
    }

    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               @AuthenticationPrincipal LoginUser loginUser) {
        Requirement requirement = requirementService.getById(id);
        if (requirement == null) {
            throw new BusinessException("需求不存在");
        }
        ensureProjectReadable(requirement.getProjectId(), loginUser);
        requirementService.removeById(id);
        return Result.success();
    }

    @GetMapping("/{id}/cases")
    public Result<List<TestCase>> cases(@PathVariable Long id,
                                        @AuthenticationPrincipal LoginUser loginUser) {
        Requirement requirement = requirementService.getById(id);
        if (requirement == null) {
            throw new BusinessException("需求不存在");
        }
        ensureProjectReadable(requirement.getProjectId(), loginUser);

        List<Long> caseIds = requirementTestCaseService.listCaseIdsByRequirementId(id);
        if (caseIds.isEmpty()) {
            return Result.success(List.of());
        }
        return Result.success(testCaseService.listByIds(caseIds));
    }

    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @PostMapping("/{id}/cases")
    public Result<Void> bindCases(@PathVariable Long id,
                                  @Valid @RequestBody RequirementBindCasesRequest request,
                                  @AuthenticationPrincipal LoginUser loginUser) {
        Requirement requirement = requirementService.getById(id);
        if (requirement == null) {
            throw new BusinessException("需求不存在");
        }
        ensureProjectReadable(requirement.getProjectId(), loginUser);

        for (Long caseId : request.getCaseIds()) {
            TestCase testCase = testCaseService.getById(caseId);
            if (testCase == null) {
                throw new BusinessException("存在无效用例ID：" + caseId);
            }
            if (!requirement.getProjectId().equals(testCase.getProjectId())) {
                throw new BusinessException("用例与需求不在同一项目，无法绑定：" + caseId);
            }
            requirementTestCaseService.bindCase(id, caseId, loginUser.getSysUser().getId());
        }
        return Result.success();
    }

    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @DeleteMapping("/{id}/cases/{caseId}")
    public Result<Void> unbindCase(@PathVariable Long id,
                                   @PathVariable Long caseId,
                                   @AuthenticationPrincipal LoginUser loginUser) {
        Requirement requirement = requirementService.getById(id);
        if (requirement == null) {
            throw new BusinessException("需求不存在");
        }
        ensureProjectReadable(requirement.getProjectId(), loginUser);

        requirementTestCaseService.unbindCase(id, caseId);
        return Result.success();
    }

    @GetMapping("/{id}/traceability")
    public Result<Map<String, Object>> traceability(@PathVariable Long id,
                                                     @AuthenticationPrincipal LoginUser loginUser) {
        Requirement requirement = requirementService.getById(id);
        if (requirement == null) {
            throw new BusinessException("需求不存在");
        }
        ensureProjectReadable(requirement.getProjectId(), loginUser);
        return Result.success(requirementService.buildTraceabilityDetail(id));
    }

    private void ensureProjectReadable(Long projectId, LoginUser loginUser) {
        if (loginUser.getRoles().contains("ADMIN")) {
            return;
        }
        boolean joined = projectMemberService.lambdaQuery()
                .eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, loginUser.getSysUser().getId())
                .exists();
        if (!joined) {
            throw new BusinessException("无权访问该项目下的需求数据");
        }
    }
}
