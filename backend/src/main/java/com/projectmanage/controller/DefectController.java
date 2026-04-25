package com.projectmanage.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectmanage.common.BusinessException;
import com.projectmanage.common.PageResult;
import com.projectmanage.common.Result;
import com.projectmanage.entity.Defect;
import com.projectmanage.entity.TestCase;
import com.projectmanage.security.LoginUser;
import com.projectmanage.service.DefectService;
import com.projectmanage.service.TestCaseDefectService;
import com.projectmanage.service.TestCaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 缺陷 Controller
 */
@RestController
@RequestMapping("/defects")
@RequiredArgsConstructor
public class DefectController {

    private final DefectService defectService;
    private final TestCaseService testCaseService;
    private final TestCaseDefectService testCaseDefectService;
    private final com.projectmanage.service.ProjectMemberService projectMemberService;

    /** 缺陷分页列表（非ADMIN只返回自己参与项目的缺陷） */
    @GetMapping
    public Result<PageResult<Defect>> list(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer severity,
            @AuthenticationPrincipal LoginUser loginUser) {

        boolean isAdmin = loginUser.getRoles().contains("ADMIN");
        List<Long> allowedIds = null;
        if (!isAdmin) {
            allowedIds = projectMemberService.lambdaQuery()
                    .eq(com.projectmanage.entity.ProjectMember::getUserId, loginUser.getSysUser().getId())
                    .list()
                    .stream().map(com.projectmanage.entity.ProjectMember::getProjectId).toList();
            if (allowedIds.isEmpty()) {
                return Result.success(new PageResult<>(0L, List.of(), current, size));
            }
        }
        final List<Long> finalAllowedIds = allowedIds;

        LambdaQueryWrapper<Defect> wrapper = new LambdaQueryWrapper<Defect>()
                .in(!isAdmin, Defect::getProjectId, finalAllowedIds)
                .eq(projectId != null, Defect::getProjectId, projectId)
                .like(StringUtils.hasText(title), Defect::getTitle, title)
                .eq(status != null, Defect::getStatus, status)
                .eq(severity != null, Defect::getSeverity, severity)
                .orderByDesc(Defect::getCreatedAt);

        Page<Defect> page = defectService.page(new Page<>(current, size), wrapper);
        return Result.success(new PageResult<>(
                page.getTotal(), page.getRecords(), page.getCurrent(), page.getSize()));
    }

    /** 缺陷详情 */
    @GetMapping("/{id}")
    public Result<Defect> detail(@PathVariable Long id) {
        Defect defect = defectService.getById(id);
        if (defect == null) throw new BusinessException("缺陷不存在");
        return Result.success(defect);
    }

    /** 新建缺陷 */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @PostMapping
    public Result<Defect> create(@RequestBody Defect defect,
                                 @AuthenticationPrincipal LoginUser loginUser) {
        if (!StringUtils.hasText(defect.getDefectNo())) {
            defect.setDefectNo(defectService.generateDefectNo(defect.getProjectId()));
        }
        defect.setReportedBy(loginUser.getSysUser().getId());
        if (defect.getStatus() == null) defect.setStatus(1);
        if (defect.getPriority() == null) defect.setPriority(2);
        if (defect.getSeverity() == null) defect.setSeverity(2);
        defectService.save(defect);

        // 同步写入关联表（双向关联基于 test_case_defect）
        if (defect.getCaseId() != null) {
            testCaseDefectService.bind(defect.getCaseId(), defect.getId(), loginUser.getSysUser().getId());
        }
        return Result.success(defect);
    }

    /** 更新缺陷 */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER','DEVELOPER')")
    @PutMapping("/{id}")
    public Result<Defect> update(@PathVariable Long id,
                                 @RequestBody Defect defect,
                                 @AuthenticationPrincipal LoginUser loginUser) {
        Defect exist = defectService.getById(id);
        if (exist == null) throw new BusinessException("缺陷不存在");
        defect.setId(id);
        defectService.updateById(defect);

        // 同步关联表（保留单一主关联）
        List<Long> oldCaseIds = testCaseDefectService.listCaseIdsByDefectId(id);
        oldCaseIds.forEach(caseId -> testCaseDefectService.unbind(caseId, id));
        if (defect.getCaseId() != null) {
            testCaseDefectService.bind(defect.getCaseId(), id, loginUser.getSysUser().getId());
        }

        return Result.success(defectService.getById(id));
    }

    /** 删除缺陷 */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (defectService.getById(id) == null) throw new BusinessException("缺陷不存在");
        defectService.removeById(id);

        // 清理关联表
        List<Long> caseIds = testCaseDefectService.listCaseIdsByDefectId(id);
        caseIds.forEach(caseId -> testCaseDefectService.unbind(caseId, id));
        return Result.success();
    }

    /** 更新缺陷状态 */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER','DEVELOPER')")
    @PatchMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @RequestBody Map<String, Integer> body) {
        Defect defect = defectService.getById(id);
        if (defect == null) throw new BusinessException("缺陷不存在");
        defect.setStatus(body.get("status"));
        defectService.updateById(defect);
        return Result.success();
    }

    /** 统计各状态数量（用于报表） */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(@RequestParam(required = false) Long projectId) {
        LambdaQueryWrapper<Defect> base = new LambdaQueryWrapper<Defect>()
                .eq(projectId != null, Defect::getProjectId, projectId);
        long total = defectService.count(base);
        long open = defectService.count(new LambdaQueryWrapper<Defect>()
                .eq(projectId != null, Defect::getProjectId, projectId)
                .in(Defect::getStatus, 1, 2, 6));
        long fixed = defectService.count(new LambdaQueryWrapper<Defect>()
                .eq(projectId != null, Defect::getProjectId, projectId)
                .eq(Defect::getStatus, 3));
        long closed = defectService.count(new LambdaQueryWrapper<Defect>()
                .eq(projectId != null, Defect::getProjectId, projectId)
                .eq(Defect::getStatus, 4));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("total", total);
        map.put("open", open);
        map.put("fixed", fixed);
        map.put("closed", closed);
        return Result.success(map);
    }

    /** 查询某个用例关联的所有缺陷（优先走关联表） */
    @GetMapping("/by-case/{caseId}")
    public Result<List<Defect>> byCaseId(@PathVariable Long caseId) {
        List<Long> defectIds = testCaseDefectService.listDefectIdsByCaseId(caseId);
        List<Defect> list;
        if (!defectIds.isEmpty()) {
            list = defectService.lambdaQuery()
                    .in(Defect::getId, defectIds)
                    .orderByDesc(Defect::getCreatedAt)
                    .list();
        } else {
            // 兼容旧数据：从 defect.case_id 查询
            list = defectService.lambdaQuery()
                    .eq(Defect::getCaseId, caseId)
                    .orderByDesc(Defect::getCreatedAt)
                    .list();
        }
        return Result.success(list);
    }

    /** 查询某个缺陷关联的用例列表 */
    @GetMapping("/{id}/cases")
    public Result<List<TestCase>> defectCases(@PathVariable Long id) {
        if (defectService.getById(id) == null) throw new BusinessException("缺陷不存在");
        List<Long> caseIds = testCaseDefectService.listCaseIdsByDefectId(id);
        if (caseIds.isEmpty()) return Result.success(List.of());
        return Result.success(testCaseService.listByIds(caseIds));
    }

    /** 绑定缺陷-用例 */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER','DEVELOPER')")
    @PostMapping("/{id}/cases")
    public Result<Void> bindCase(@PathVariable Long id,
                                 @RequestBody Map<String, Object> body,
                                 @AuthenticationPrincipal LoginUser loginUser) {
        if (defectService.getById(id) == null) throw new BusinessException("缺陷不存在");
        Long caseId = body.get("caseId") == null ? null : Long.valueOf(body.get("caseId").toString());
        if (caseId == null || testCaseService.getById(caseId) == null) throw new BusinessException("用例不存在");
        testCaseDefectService.bind(caseId, id, loginUser.getSysUser().getId());
        return Result.success();
    }

    /** 解绑缺陷-用例 */
    @PreAuthorize("hasAnyRole('ADMIN','TESTER','DEVELOPER')")
    @DeleteMapping("/{id}/cases/{caseId}")
    public Result<Void> unbindCase(@PathVariable Long id, @PathVariable Long caseId) {
        testCaseDefectService.unbind(caseId, id);
        return Result.success();
    }
}
